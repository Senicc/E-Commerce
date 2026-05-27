package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.service.PaymentService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Endpoint Stripe Webhook.
 *
 * IMPORTANT : ce endpoint DOIT être exclu du filtre JWT dans SecurityConfig.
 * Stripe n'envoie pas de token — il signe la requête avec le webhook secret.
 *
 * À ajouter dans SecurityConfig.authorizeHttpRequests :
 *   .requestMatchers("/payments/webhook").permitAll()
 *
 * Et dans JwtAuthFilter.shouldNotFilter :
 *   || path.equals("/payments/webhook")
 */
@Slf4j
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class StripeWebhookController {

    private final PaymentService paymentService;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    // POST /api/payments/webhook
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {

        // 1. Vérifier la signature Stripe (empêche les faux webhooks)
        Event event;
        try {
            event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            log.warn("Signature webhook Stripe invalide : {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Signature invalide");
        }

        log.info("Webhook Stripe reçu : type={} id={}", event.getType(), event.getId());

        // 2. Extraire l'objet PaymentIntent
        StripeObject stripeObject = event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);

        if (!(stripeObject instanceof PaymentIntent paymentIntent)) {
            // On ne traite que les PaymentIntent events ici
            // D'autres types (charge, refund…) arrivent aussi — les ignorer proprement
            log.debug("Événement non PaymentIntent ignoré : {}", event.getType());
            return ResponseEntity.ok("Ignored");
        }

        // 3. Construire une map des données brutes pour la traçabilité
        Map<String, Object> rawData = extractRawData(paymentIntent);

        // 4. Déléguer au service métier
        try {
            paymentService.handleWebhookEvent(
                    event.getType(),
                    paymentIntent.getId(),
                    rawData
            );
        } catch (Exception e) {
            // Ne jamais retourner 5xx à Stripe (il réessaierait en boucle)
            log.error("Erreur traitement webhook {} : {}", event.getType(), e.getMessage());
        }

        // 5. Toujours retourner 200 à Stripe
        return ResponseEntity.ok("OK");
    }

    private Map<String, Object> extractRawData(PaymentIntent pi) {
        Map<String, Object> data = new HashMap<>();
        data.put("id",       pi.getId());
        data.put("status",   pi.getStatus());
        data.put("amount",   pi.getAmount());
        data.put("currency", pi.getCurrency());
        if (pi.getLastPaymentError() != null) {
            Map<String, Object> error = new HashMap<>();
            error.put("code",    pi.getLastPaymentError().getCode());
            error.put("message", pi.getLastPaymentError().getMessage());
            error.put("type",    pi.getLastPaymentError().getType());
            data.put("last_payment_error", error);
        }
        return data;
    }
}
