package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.CreatePaymentIntentRequest;
import com.ecommerce.ecommercebackend.dto.response.PaymentIntentResponse;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.entity.enums.PaymentProvider;
import com.ecommerce.ecommercebackend.entity.enums.PaymentStatus;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.OrderRepository;
import com.ecommerce.ecommercebackend.repository.PaymentRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderRepository      orderRepository;
    private final PaymentRepository    paymentRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${stripe.currency:MGA}")
    private String currency;

    // ----------------------------------------------------------
    // 1. Créer un PaymentIntent Stripe
    //    Le frontend reçoit le clientSecret et finalise le paiement
    //    via Stripe.js (card, mobile money, etc.)
    // ----------------------------------------------------------

    @Transactional
    public PaymentIntentResponse createPaymentIntent(User customer,
                                                     CreatePaymentIntentRequest request) {
        Order order = findOrder(request.orderId());
        checkOrderOwner(order, customer);

        // Empêcher un double paiement
        if (paymentRepository.existsByOrderAndStatus(order, PaymentStatus.COMPLETED)) {
            throw new BusinessException("Cette commande est déjà payée");
        }

        // Stripe travaille en centimes (ou sous-unités)
        // MGA : pas de sous-unité → on multiplie par 1
        long amountInSmallestUnit = toStripeAmount(order.getTotalAmount());

        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInSmallestUnit)
                    .setCurrency(currency.toLowerCase())
                    .setDescription("Commande " + order.getOrderNumber())
                    .putMetadata("orderId",      order.getId().toString())
                    .putMetadata("orderNumber",  order.getOrderNumber())
                    .putMetadata("customerId",   customer.getId().toString())
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build())
                    .build();

            PaymentIntent intent = PaymentIntent.create(params);

            // Enregistrer le paiement en BDD avec statut PENDING
            Payment payment = Payment.builder()
                    .order(order)
                    .provider(PaymentProvider.STRIPE)
                    .transactionId(intent.getId())
                    .amount(order.getTotalAmount())
                    .currency(currency)
                    .status(PaymentStatus.PENDING)
                    .metadata(stripeObjectToMap(intent))
                    .build();
            paymentRepository.save(payment);

            log.info("PaymentIntent créé : {} pour commande {}",
                    intent.getId(), order.getOrderNumber());

            return new PaymentIntentResponse(
                    intent.getClientSecret(),
                    intent.getId(),
                    order.getTotalAmount(),
                    currency,
                    intent.getStatus(),
                    order.getId(),
                    order.getOrderNumber()
            );

        } catch (StripeException e) {
            log.error("Erreur Stripe createPaymentIntent : {}", e.getMessage());
            throw new BusinessException("Impossible d'initier le paiement : " + e.getMessage());
        }
    }

    // ----------------------------------------------------------
    // 2. Confirmer manuellement un paiement (ex: cash en boutique)
    // ----------------------------------------------------------

    @Transactional
    public Payment confirmCashPayment(UUID orderId, User caissier) {
        Order order = findOrder(orderId);

        Payment payment = Payment.builder()
                .order(order)
                .provider(PaymentProvider.CASH)
                .amount(order.getTotalAmount())
                .currency(currency)
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now())
                .metadata(Map.of("confirmedBy", caissier.getEmail(),
                        "method", "CASH"))
                .build();
        paymentRepository.save(payment);

        // Confirmer la commande automatiquement
        order.setStatus(OrderStatus.CONFIRMED);
        order.setHandledBy(caissier);
        orderRepository.save(order);

        notifyCustomerPaymentSuccess(order);
        log.info("Paiement cash confirmé : commande {} par {}",
                order.getOrderNumber(), caissier.getEmail());
        return payment;
    }

    // ----------------------------------------------------------
    // 3. Traiter les webhooks Stripe
    //    (appelé par StripeWebhookController après vérification)
    // ----------------------------------------------------------

    @Transactional
    public void handleWebhookEvent(String eventType, String paymentIntentId,
                                   Map<String, Object> rawData) {
        log.info("Webhook Stripe reçu : {} / {}", eventType, paymentIntentId);

        Payment payment = paymentRepository.findByTransactionId(paymentIntentId)
                .orElse(null);

        if (payment == null) {
            log.warn("Paiement introuvable pour PaymentIntent : {}", paymentIntentId);
            return;
        }

        Order order = payment.getOrder();

        switch (eventType) {

            case "payment_intent.succeeded" -> {
                payment.setStatus(PaymentStatus.COMPLETED);
                payment.setPaidAt(LocalDateTime.now());
                payment.setMetadata(rawData);
                paymentRepository.save(payment);

                // Confirmer la commande
                order.setStatus(OrderStatus.CONFIRMED);
                orderRepository.save(order);

                notifyCustomerPaymentSuccess(order);
                log.info("Paiement réussi : commande {}", order.getOrderNumber());
            }

            case "payment_intent.payment_failed" -> {
                String failureMsg = extractFailureReason(rawData);
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(failureMsg);
                payment.setMetadata(rawData);
                paymentRepository.save(payment);

                notifyCustomerPaymentFailed(order, failureMsg);
                log.warn("Paiement échoué : commande {} — {}", order.getOrderNumber(), failureMsg);
            }

            case "payment_intent.canceled" -> {
                payment.setStatus(PaymentStatus.CANCELLED);
                payment.setMetadata(rawData);
                paymentRepository.save(payment);
                log.info("Paiement annulé : commande {}", order.getOrderNumber());
            }

            case "charge.refunded" -> {
                payment.setStatus(PaymentStatus.REFUNDED);
                payment.setRefundedAt(LocalDateTime.now());
                paymentRepository.save(payment);

                order.setStatus(OrderStatus.REFUNDED);
                orderRepository.save(order);
                log.info("Remboursement Stripe confirmé : commande {}", order.getOrderNumber());
            }

            default -> log.debug("Événement Stripe ignoré : {}", eventType);
        }
    }

    // ----------------------------------------------------------
    // 3b. Simulation de paiement (pour tests sans webhook)
    // ----------------------------------------------------------

    @Transactional
    public void simulatePaymentSuccess(UUID orderId) {
        Order order = findOrder(orderId);
        if (paymentRepository.existsByOrderAndStatus(order, PaymentStatus.COMPLETED)) {
            throw new BusinessException("Cette commande est déjà payée");
        }

        Payment payment = paymentRepository.findByOrderAndStatus(order, PaymentStatus.PENDING)
                .orElseGet(() -> Payment.builder()
                        .order(order)
                        .provider(PaymentProvider.STRIPE)
                        .transactionId("sim_" + UUID.randomUUID())
                        .amount(order.getTotalAmount())
                        .currency(currency)
                        .status(PaymentStatus.PENDING)
                        .build());

        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setPaidAt(LocalDateTime.now());
        payment.setMetadata(Map.of("simulation", true, "method", "MOCK_STRIPE"));
        paymentRepository.save(payment);

        order.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(order);

        notifyCustomerPaymentSuccess(order);
        log.info("[SIMULATION] Paiement réussi : commande {}", order.getOrderNumber());
    }

    // ----------------------------------------------------------
    // 4. Rembourser un paiement
    // ----------------------------------------------------------

    @Transactional
    public Payment refund(UUID orderId, BigDecimal amount, String reason) {
        Order order = findOrder(orderId);
        Payment payment = paymentRepository.findByOrderAndStatus(order, PaymentStatus.COMPLETED)
                .orElseThrow(() -> new BusinessException(
                        "Aucun paiement complété trouvé pour cette commande"));

        if (payment.getProvider() != PaymentProvider.STRIPE) {
            // Remboursement manuel pour cash
            payment.setStatus(PaymentStatus.REFUNDED);
            payment.setRefundAmount(amount != null ? amount : payment.getAmount());
            payment.setRefundedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            order.setStatus(OrderStatus.REFUNDED);
            orderRepository.save(order);
            return payment;
        }

        try {
            RefundCreateParams.Builder refundBuilder = RefundCreateParams.builder()
                    .setPaymentIntent(payment.getTransactionId());

            if (amount != null) {
                refundBuilder.setAmount(toStripeAmount(amount));
            }
            if (reason != null) {
                refundBuilder.setReason(mapRefundReason(reason));
            }

            Refund refund = Refund.create(refundBuilder.build());

            payment.setRefundAmount(amount != null ? amount : payment.getAmount());
            payment.setRefundedAt(LocalDateTime.now());
            payment.setStatus(PaymentStatus.REFUNDED);
            Map<String, Object> meta = new HashMap<>(
                    payment.getMetadata() != null ? payment.getMetadata() : Map.of());
            meta.put("refundId", refund.getId());
            meta.put("refundStatus", refund.getStatus());
            payment.setMetadata(meta);
            paymentRepository.save(payment);

            order.setStatus(OrderStatus.REFUNDED);
            orderRepository.save(order);

            log.info("Remboursement Stripe créé : {} pour commande {}",
                    refund.getId(), order.getOrderNumber());
            return payment;

        } catch (StripeException e) {
            log.error("Erreur remboursement Stripe : {}", e.getMessage());
            throw new BusinessException("Impossible d'effectuer le remboursement : " + e.getMessage());
        }
    }

    // ----------------------------------------------------------
    // 5. Récupérer le statut d'un paiement
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Payment> getOrderPayments(UUID orderId) {
        Order order = findOrder(orderId);
        return paymentRepository.findByOrderOrderByCreatedAtDesc(order);
    }

    // ----------------------------------------------------------
    // Notifications WebSocket
    // ----------------------------------------------------------

    private void notifyCustomerPaymentSuccess(Order order) {
        messagingTemplate.convertAndSendToUser(
                order.getCustomer().getId().toString(),
                "/queue/payment",
                Map.of(
                        "event",       "PAYMENT_SUCCESS",
                        "orderNumber", order.getOrderNumber(),
                        "amount",      order.getTotalAmount(),
                        "message",     "Votre paiement a été confirmé !"
                )
        );
    }

    private void notifyCustomerPaymentFailed(Order order, String reason) {
        messagingTemplate.convertAndSendToUser(
                order.getCustomer().getId().toString(),
                "/queue/payment",
                Map.of(
                        "event",       "PAYMENT_FAILED",
                        "orderNumber", order.getOrderNumber(),
                        "message",     "Paiement refusé : " + (reason != null ? reason : "Erreur inconnue")
                )
        );
    }

    // ----------------------------------------------------------
    // Helpers privés
    // ----------------------------------------------------------

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable : " + orderId));
    }

    private void checkOrderOwner(Order order, User user) {
        if (!order.getCustomer().getId().equals(user.getId())) {
            throw new BusinessException("Cette commande ne vous appartient pas");
        }
    }

    /**
     * Stripe utilise les sous-unités (centimes pour EUR/USD).
     * Pour MGA (ariary malgache), la plus petite unité est l'ariary lui-même (pas de centime).
     * On multiplie par 100 pour EUR/USD, par 1 pour MGA.
     */
    private long toStripeAmount(BigDecimal amount) {
        // MGA est une devise "zero-decimal" selon Stripe
        if ("MGA".equalsIgnoreCase(currency) || "JPY".equalsIgnoreCase(currency)) {
            return amount.longValue();
        }
        return amount.multiply(BigDecimal.valueOf(100)).longValue();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> stripeObjectToMap(PaymentIntent intent) {
        try {
            return Map.of(
                    "id",       intent.getId(),
                    "status",   intent.getStatus(),
                    "amount",   intent.getAmount(),
                    "currency", intent.getCurrency()
            );
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String extractFailureReason(Map<String, Object> rawData) {
        try {
            Object lastError = rawData.get("last_payment_error");
            if (lastError instanceof Map<?, ?> errorMap) {
                Object msg = errorMap.get("message");
                return msg != null ? msg.toString() : "Paiement refusé";
            }
        } catch (Exception ignored) {}
        return "Paiement refusé";
    }

    private RefundCreateParams.Reason mapRefundReason(String reason) {
        return switch (reason.toUpperCase()) {
            case "DUPLICATE"        -> RefundCreateParams.Reason.DUPLICATE;
            case "FRAUDULENT"       -> RefundCreateParams.Reason.FRAUDULENT;
            default                 -> RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER;
        };
    }
}