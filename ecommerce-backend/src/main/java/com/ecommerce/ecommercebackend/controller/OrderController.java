package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.CreateOrderRequest;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.OrderResponse;
import com.ecommerce.ecommercebackend.dto.response.PageResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "Commandes", description = "Passer et gérer les commandes")
public class OrderController {

    private final OrderService orderService;

    // ----------------------------------------------------------------
    // CLIENT
    // ----------------------------------------------------------------

    // POST /api/orders  — passer une commande
    @PostMapping
    @Operation(summary = "Passer une commande")
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal User currentUser) {
        OrderResponse order = orderService.placeOrder(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Commande passée avec succès", order));
    }

    // GET /api/orders/my  — mes commandes
    @GetMapping("/my")
    @Operation(summary = "Mes commandes")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getMyOrders(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(orderService.getMyOrders(currentUser, pageable))));
    }

    // GET /api/orders/{id}  — détail d'une commande
    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une commande")
    public ResponseEntity<ApiResponse<OrderResponse>> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getById(id, currentUser)));
    }

    // PATCH /api/orders/{id}/cancel  — annuler par le client
    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler une commande (client)")
    public ResponseEntity<ApiResponse<OrderResponse>> cancel(
            @PathVariable UUID id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Commande annulée",
                orderService.cancelByCustomer(id, currentUser, reason)));
    }

    // ----------------------------------------------------------------
    // CAISSIER + ADMIN
    // ----------------------------------------------------------------

    // GET /api/orders/all  — toutes les commandes
    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Toutes les commandes (admin/caissier)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getAll(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(orderService.getAllOrders(status, from, to, pageable))));
    }

    // GET /api/orders/pending  — commandes en attente (dashboard caissier)
    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Commandes en attente de traitement")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getPending() {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getPendingOrders()));
    }

    // PATCH /api/orders/{id}/status  — changer le statut
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Mettre à jour le statut d'une commande")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable UUID id,
            @RequestParam OrderStatus status,
            @RequestParam(required = false) String note,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Statut mis à jour",
                orderService.updateStatus(id, status, currentUser, note)));
    }

    // PATCH /api/orders/{id}/assign  — assigner un caissier
    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Assigner un caissier à la commande")
    public ResponseEntity<ApiResponse<OrderResponse>> assign(
            @PathVariable UUID id,
            @RequestParam UUID agentId) {
        return ResponseEntity.ok(ApiResponse.ok("Caissier assigné",
                orderService.assignCaissier(id, agentId)));
    }
}
