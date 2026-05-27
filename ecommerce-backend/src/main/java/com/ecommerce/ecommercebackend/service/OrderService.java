package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.CreateOrderRequest;
import com.ecommerce.ecommercebackend.dto.response.OrderResponse;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository          orderRepository;
    private final ProductVariantRepository variantRepository;
    private final CartItemRepository       cartRepository;
    private final CouponRepository         couponRepository;
    private final UserRepository           userRepository;
    private final ProductRepository        productRepository;
    private final SimpMessagingTemplate    messagingTemplate;

    // ----------------------------------------------------------
    // Passer une commande
    // ----------------------------------------------------------

    @Transactional
    public OrderResponse placeOrder(User detachedCustomer, CreateOrderRequest request) {

        User customer = userRepository.findById(detachedCustomer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        // 1. Récupérer l'adresse
        Address address = customer.getAddresses().stream()
                .filter(a -> a.getId().equals(request.addressId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Adresse introuvable"));

        // 2. Construire les items + vérifier le stock
        List<OrderItem> items = new ArrayList<>();
        for (CreateOrderRequest.OrderItemRequest itemReq : request.items()) {
            ProductVariant variant = variantRepository.findById(itemReq.variantId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Variante introuvable : " + itemReq.variantId()));

            if (!variant.isActive()) {
                throw new BusinessException("Le produit « " + variant.getProduct().getName() + " » n'est plus disponible");
            }
            if (variant.getStockQuantity() < itemReq.quantity()) {
                throw new BusinessException(
                        "Stock insuffisant pour « " + variant.getProduct().getName()
                                + " » (" + variant.getVariantLabel() + "). "
                                + "Disponible : " + variant.getStockQuantity());
            }

            BigDecimal unitPrice = variant.getEffectivePrice();
            items.add(OrderItem.builder()
                    .variant(variant)
                    .productName(variant.getProduct().getName())
                    .variantInfo(variant.getVariantLabel())
                    .sku(variant.getSku())
                    .quantity(itemReq.quantity())
                    .unitPrice(unitPrice)
                    .totalPrice(unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity())))
                    .imageUrl(variant.getImageUrl() != null
                            ? variant.getImageUrl()
                            : variant.getProduct().getMainImageUrl())
                    .build());
        }

        // 3. Calculer le sous-total
        BigDecimal subtotal = items.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 4. Appliquer le coupon
        BigDecimal discount = BigDecimal.ZERO;
        Coupon coupon = null;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            coupon = couponRepository.findByCodeAndIsActiveTrue(request.couponCode())
                    .orElseThrow(() -> new BusinessException("Code promo invalide ou expiré"));
            if (!coupon.isValid()) throw new BusinessException("Code promo expiré ou limite atteinte");
            if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
                throw new BusinessException("Montant minimum pour ce code promo : "
                        + coupon.getMinOrderAmount() + " MGA");
            }
            discount = coupon.calculateDiscount(subtotal);
        }

        // 5. Frais de livraison (logique simple — à adapter)
        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(50_000)) >= 0
                ? BigDecimal.ZERO        // livraison gratuite au-dessus de 50 000 MGA
                : BigDecimal.valueOf(5_000);

        BigDecimal total = subtotal.add(shipping).subtract(discount);

        // 6. Créer la commande
        Order order = Order.builder()
                .customer(customer)
                .address(address)
                .status(OrderStatus.PENDING)
                .subtotal(subtotal)
                .shippingCost(shipping)
                .discountAmount(discount)
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(total)
                .coupon(coupon)
                .couponCode(request.couponCode())
                .notes(request.notes())
                .shippingAddress(buildAddressSnapshot(address))
                .build();

        items.forEach(order::addItem);
        orderRepository.save(order);

        // 7. Décrémenter le stock de chaque variante (thread-safe)
        for (CreateOrderRequest.OrderItemRequest itemReq : request.items()) {
            int updated = variantRepository.decrementStock(itemReq.variantId(), itemReq.quantity());
            if (updated == 0) {
                throw new BusinessException("Race condition : stock insuffisant pour la variante "
                        + itemReq.variantId() + ". Veuillez réessayer.");
            }
            // Incrémenter total_sold sur le produit
            variantRepository.findById(itemReq.variantId()).ifPresent(v ->
                    productRepository.incrementTotalSold(v.getProduct().getId(), itemReq.quantity()));
        }

        // 8. Incrémenter le compteur d'usage du coupon
        if (coupon != null) couponRepository.incrementUsage(coupon.getId());

        // 9. Vider le panier
        cartRepository.deleteAllByUser(customer);

        // 10. Notifier les caissiers via WebSocket
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", order.getId());
        payload.put("orderNumber", order.getOrderNumber());
        payload.put("total", total);
        payload.put("customerName", customer.getFullName() != null ? customer.getFullName() : customer.getEmail());
        messagingTemplate.convertAndSend("/topic/orders/new", payload);

        log.info("Commande créée : {} pour {}", order.getOrderNumber(), customer.getEmail());
        return toResponse(order);
    }

    // ----------------------------------------------------------
    // Changer le statut d'une commande (caissier / admin)
    // ----------------------------------------------------------

    @Transactional
    public OrderResponse updateStatus(UUID orderId, OrderStatus newStatus,
                                      User changedBy, String note) {
        Order order = findOrThrow(orderId);
        validateStatusTransition(order.getStatus(), newStatus);

        OrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);

        // Timestamps spécifiques
        if (newStatus == OrderStatus.SHIPPED)    order.setShippedAt(LocalDateTime.now());
        if (newStatus == OrderStatus.DELIVERED)  order.setDeliveredAt(LocalDateTime.now());

        // Historique
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .changedBy(changedBy)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .note(note)
                .build();
        order.getStatusHistory().add(history);

        orderRepository.save(order);

        // Si annulation → remettre le stock
        if (newStatus == OrderStatus.CANCELLED) restoreStock(order);

        // Notifier le client via WebSocket
        messagingTemplate.convertAndSendToUser(
                order.getCustomer().getId().toString(),
                "/queue/order-status",
                Map.of("orderNumber", order.getOrderNumber(), "newStatus", newStatus)
        );

        log.info("Commande {} : {} → {} par {}", order.getOrderNumber(),
                oldStatus, newStatus, changedBy.getEmail());
        return toResponse(order);
    }

    // ----------------------------------------------------------
    // Annuler (par le client)
    // ----------------------------------------------------------

    @Transactional
    public OrderResponse cancelByCustomer(UUID orderId, User customer, String reason) {
        Order order = findOrThrow(orderId);
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new BusinessException("Vous ne pouvez pas annuler cette commande");
        }
        if (!order.isCancellable()) {
            throw new BusinessException("Cette commande ne peut plus être annulée (statut : " + order.getStatus() + ")");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledReason(reason);
        orderRepository.save(order);
        restoreStock(order);
        log.info("Commande {} annulée par le client", order.getOrderNumber());
        return toResponse(order);
    }

    // ----------------------------------------------------------
    // Assigner un caissier à une commande
    // ----------------------------------------------------------

    @Transactional
    public OrderResponse assignCaissier(UUID orderId, UUID agentId) {
        Order order = findOrThrow(orderId);
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent introuvable"));
        order.setHandledBy(agent);
        orderRepository.save(order);
        return toResponse(order);
    }

    // ----------------------------------------------------------
    // Lectures
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public OrderResponse getById(UUID id, User requester) {
        Order order = findOrThrow(id);
        // Un client ne peut voir que ses propres commandes
        if (requester.getRole().name().equals("CLIENT")
                && !order.getCustomer().getId().equals(requester.getId())) {
            throw new BusinessException("Accès non autorisé");
        }
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(User customer, Pageable pageable) {
        return orderRepository.findByCustomerOrderByCreatedAtDesc(customer, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(OrderStatus status,
                                            LocalDateTime from, LocalDateTime to,
                                            Pageable pageable) {
        return orderRepository.findAllFiltered(status, from, to, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getPendingOrders() {
        return orderRepository.findByStatusInOrderByCreatedAtAsc(
                        List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED))
                .stream().map(this::toResponse).toList();
    }

    // ----------------------------------------------------------
    // Helpers privés
    // ----------------------------------------------------------

    private Order findOrThrow(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable : " + id));
    }

    private void restoreStock(Order order) {
        order.getItems().forEach(item -> {
            if (item.getVariant() != null) {
                variantRepository.incrementStock(item.getVariant().getId(), item.getQuantity());
            }
        });
    }

    private Map<String, Object> buildAddressSnapshot(Address a) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("fullName",    a.getFullName());
        snapshot.put("phone",       a.getPhone());
        snapshot.put("street",      a.getStreet());
        snapshot.put("city",        a.getCity());
        snapshot.put("postalCode",  a.getPostalCode());
        snapshot.put("country",     a.getCountry());
        return snapshot;
    }

    /** Transitions autorisées */
    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        Map<OrderStatus, List<OrderStatus>> allowed = Map.of(
                OrderStatus.PENDING,    List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
                OrderStatus.CONFIRMED,  List.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
                OrderStatus.PROCESSING, List.of(OrderStatus.SHIPPED),
                OrderStatus.SHIPPED,    List.of(OrderStatus.DELIVERED),
                OrderStatus.DELIVERED,  List.of(OrderStatus.REFUNDED)
        );
        if (!allowed.getOrDefault(current, List.of()).contains(next)) {
            throw new BusinessException("Transition invalide : " + current + " → " + next);
        }
    }

    // ----------------------------------------------------------
    // Mapper entité → DTO
    // ----------------------------------------------------------

    public OrderResponse toResponse(Order o) {
        List<OrderResponse.ItemInfo> items = o.getItems().stream().map(i ->
                new OrderResponse.ItemInfo(
                        i.getVariant() != null ? i.getVariant().getId() : null,
                        i.getProductName(), i.getVariantInfo(), i.getSku(),
                        i.getQuantity(), i.getUnitPrice(), i.getTotalPrice(), i.getImageUrl()
                )).toList();

        OrderResponse.CustomerInfo customer = new OrderResponse.CustomerInfo(
                o.getCustomer().getId(), o.getCustomer().getFullName(),
                o.getCustomer().getEmail(), o.getCustomer().getPhone());

        // Snapshot adresse livraison
        Map<String, Object> snap = o.getShippingAddress();
        OrderResponse.AddressInfo addr = snap == null ? null : new OrderResponse.AddressInfo(
                str(snap, "fullName"), str(snap, "street"), str(snap, "city"),
                str(snap, "postalCode"), str(snap, "country"));

        // Dernier paiement
        OrderResponse.PaymentInfo lastPayment = o.getPayments().isEmpty() ? null
                : o.getPayments().stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .map(p -> new OrderResponse.PaymentInfo(
                        p.getId(), p.getProvider().name(),
                        p.getAmount(), p.getStatus(), p.getPaidAt()))
                .orElse(null);

        return new OrderResponse(
                o.getId(), o.getOrderNumber(), o.getStatus(),
                customer, addr, items,
                o.getSubtotal(), o.getShippingCost(), o.getDiscountAmount(),
                o.getTaxAmount(), o.getTotalAmount(), o.getCouponCode(),
                lastPayment, o.getNotes(),
                o.getShippedAt(), o.getDeliveredAt(),
                o.getCreatedAt(), o.getUpdatedAt()
        );
    }

    private String str(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }
}