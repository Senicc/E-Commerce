package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.PageResponse;
import com.ecommerce.ecommercebackend.dto.response.ReviewResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@Tag(name = "Avis", description = "Avis et notes produits")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/product/{productId}")
    @Operation(summary = "Avis d'un produit")
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> getProductReviews(
            @PathVariable UUID productId,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(
                reviewService.getProductReviews(productId, pageable))));
    }

    @PostMapping
    @Operation(summary = "Laisser un avis (achat vérifié requis)")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Avis soumis, en attente de modération",
                        reviewService.create(request, currentUser)));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Avis en attente de modération")
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> getPending(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(reviewService.getPending(pageable))));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approuver un avis")
    public ResponseEntity<ApiResponse<Void>> approve(@PathVariable UUID id) {
        reviewService.approve(id);
        return ResponseEntity.ok(ApiResponse.ok("Avis approuvé"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un avis")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        reviewService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Avis supprimé"));
    }

    public record ReviewRequest(
        @NotNull UUID productId,
        UUID orderId,
        @Min(1) @Max(5) int rating,
        @Size(max = 200) String title,
        @Size(max = 2000) String body
    ) {}
}
