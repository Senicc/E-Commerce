package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.CreatePaymentIntentRequest;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.PaymentIntentResponse;
import com.ecommerce.ecommercebackend.entity.Payment;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Tag(name = "Paiements", description = "Stripe, cash et remboursements")
public class PaymentController {

    private final PaymentService paymentService;

    // POST /api/payments/intent
    // Le client crée un PaymentIntent → reçoit le clientSecret
    // → finalise avec Stripe.js côté frontend
    @PostMapping("/intent")
    @Operation(summary = "Créer un PaymentIntent Stripe")
    public ResponseEntity<ApiResponse<PaymentIntentResponse>> createIntent(
            @Valid @RequestBody CreatePaymentIntentRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.createPaymentIntent(currentUser, request)));
    }

    // POST /api/payments/cash/{orderId}  — paiement cash (caissier)
    @PostMapping("/cash/{orderId}")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Confirmer un paiement en espèces")
    public ResponseEntity<ApiResponse<Payment>> confirmCash(
            @PathVariable UUID orderId,
            @AuthenticationPrincipal User caissier) {
        return ResponseEntity.ok(ApiResponse.ok("Paiement cash confirmé",
                paymentService.confirmCashPayment(orderId, caissier)));
    }

    // POST /api/payments/simulate/{orderId}  — simulation (client)
    @PostMapping("/simulate/{orderId}")
    @Operation(summary = "Simuler un paiement réussi (utile pour le dev/démo)")
    public ResponseEntity<ApiResponse<Void>> simulate(@PathVariable UUID orderId) {
        paymentService.simulatePaymentSuccess(orderId);
        return ResponseEntity.ok(ApiResponse.ok("Paiement simulé avec succès"));
    }

    // GET /api/payments/order/{orderId}  — historique paiements d'une commande
    @GetMapping("/order/{orderId}")
    @Operation(summary = "Historique des paiements d'une commande")
    public ResponseEntity<ApiResponse<List<Payment>>> getOrderPayments(
            @PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.getOrderPayments(orderId)));
    }

    // POST /api/payments/refund/{orderId}  — rembourser (admin)
    @PostMapping("/refund/{orderId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Rembourser une commande (total ou partiel)")
    public ResponseEntity<ApiResponse<Payment>> refund(
            @PathVariable UUID orderId,
            @RequestParam(required = false) BigDecimal amount,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.ok("Remboursement effectué",
                paymentService.refund(orderId, amount, reason)));
    }
}
