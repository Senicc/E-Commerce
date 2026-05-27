package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.CartService;
import com.ecommerce.ecommercebackend.service.CartService.CartSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
@Tag(name = "Panier", description = "Gestion du panier d'achat")
public class CartController {

    private final CartService cartService;

    // GET /api/cart
    @GetMapping
    @Operation(summary = "Voir mon panier")
    public ResponseEntity<ApiResponse<CartSummary>> getCart(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(cartService.getCart(currentUser)));
    }

    // POST /api/cart/add
    @PostMapping("/add")
    @Operation(summary = "Ajouter un article au panier")
    public ResponseEntity<ApiResponse<CartSummary>> add(
            @RequestParam UUID variantId,
            @RequestParam(defaultValue = "1") int quantity,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Article ajouté",
                cartService.addToCart(currentUser, variantId, quantity)));
    }

    // PATCH /api/cart/{cartItemId}
    @PatchMapping("/{cartItemId}")
    @Operation(summary = "Modifier la quantité d'un article")
    public ResponseEntity<ApiResponse<CartSummary>> updateQty(
            @PathVariable UUID cartItemId,
            @RequestParam int quantity,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Quantité mise à jour",
                cartService.updateQuantity(currentUser, cartItemId, quantity)));
    }

    // DELETE /api/cart/{cartItemId}
    @DeleteMapping("/{cartItemId}")
    @Operation(summary = "Supprimer un article du panier")
    public ResponseEntity<ApiResponse<CartSummary>> remove(
            @PathVariable UUID cartItemId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Article supprimé",
                cartService.removeFromCart(currentUser, cartItemId)));
    }

    // DELETE /api/cart
    @DeleteMapping
    @Operation(summary = "Vider le panier")
    public ResponseEntity<ApiResponse<Void>> clear(
            @AuthenticationPrincipal User currentUser) {
        cartService.clearCart(currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Panier vidé"));
    }
}
