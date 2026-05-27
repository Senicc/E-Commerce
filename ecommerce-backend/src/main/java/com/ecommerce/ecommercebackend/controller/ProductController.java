package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.ProductRequest;
import com.ecommerce.ecommercebackend.dto.request.VariantRequest;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.PageResponse;
import com.ecommerce.ecommercebackend.dto.response.ProductResponse;
import com.ecommerce.ecommercebackend.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@Tag(name = "Produits", description = "Catalogue, recherche, stock")
public class ProductController {

    private final ProductService productService;

    /** Segments réservés (routes statiques sous /products) — évite d'interpréter "search" comme un slug. */
    private static final Set<String> RESERVED_SINGLE_SEGMENTS = Set.of(
            "search", "filter", "featured", "brands", "admin", "id", "category");

    // ----------------------------------------------------------------
    // ROUTES PUBLIQUES (pas de token requis)
    // ----------------------------------------------------------------

    // GET /api/products
    @GetMapping
    @Operation(summary = "Liste tous les produits actifs")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getAll(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(productService.getAll(pageable))));
    }

    // GET /api/products/search?q=nike
    @GetMapping("/search")
    @Operation(summary = "Recherche full-text dans les produits")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> search(
            @RequestParam String q,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(productService.search(q, pageable))));
    }

    // GET /api/products/filter?categoryId=...&minPrice=...&sort=price_asc
    @GetMapping("/filter")
    @Operation(summary = "Filtre avancé (catégorie, prix, marque, tri)")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> filter(
            @RequestParam(required = false) UUID       categoryId,
            @RequestParam(required = false) String     brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "newest")    String sort,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(productService.filter(categoryId, brand, minPrice, maxPrice, sort, pageable))));
    }

    // GET /api/products/featured
    @GetMapping("/featured")
    @Operation(summary = "Produits mis en avant (homepage)")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getFeatured()));
    }

    // GET /api/products/brands
    @GetMapping("/brands")
    @Operation(summary = "Liste des marques disponibles dans le catalogue")
    public ResponseEntity<ApiResponse<List<String>>> getBrands() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getBrands()));
    }

    // GET /api/products/category/{slug}
    @GetMapping("/category/{slug}")
    @Operation(summary = "Produits d'une catégorie")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getByCategory(
            @PathVariable String slug,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(productService.getByCategory(slug, pageable))));
    }

    // GET /api/products/{segment}
    // Un seul mapping évite l'erreur Spring "Ambiguous handler methods" entre UUID et slug.
    @GetMapping("/{segment}")
    @Operation(summary = "Détail d'un produit par UUID ou par slug URL")
    public ResponseEntity<ApiResponse<ProductResponse>> getByIdOrSlug(@PathVariable String segment) {
        String s = segment.trim();
        if (isUuid(s)) {
            return ResponseEntity.ok(ApiResponse.ok(productService.getById(UUID.fromString(s))));
        }
        if (RESERVED_SINGLE_SEGMENTS.contains(s.toLowerCase(Locale.ROOT))) {
            throw new ResourceNotFoundException("Route produit invalide : /products/" + s);
        }
        return ResponseEntity.ok(ApiResponse.ok(productService.getBySlug(s)));
    }

    private static boolean isUuid(String raw) {
        if (raw == null) return false;
        String s = raw.trim();
        if (s.length() < 32) return false;
        try {
            UUID.fromString(s);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    // GET /api/products/id/{id}
    @GetMapping("/id/{id}")
    @Operation(summary = "Détail d'un produit par ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getById(id)));
    }

    // ----------------------------------------------------------------
    // ROUTES ADMIN + CAISSIER (token requis)
    // ----------------------------------------------------------------

    // POST /api/products
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Créer un nouveau produit")
    public ResponseEntity<ApiResponse<ProductResponse>> create(
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Produit créé", productService.create(request)));
    }

    // PUT /api/products/{id}
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Modifier un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Produit modifié", productService.update(id, request)));
    }

    // DELETE /api/products/{id}  (soft delete)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Désactiver un produit (soft delete)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Produit désactivé"));
    }

    // POST /api/products/{id}/variants
    @PostMapping("/{id}/variants")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Ajouter une variante à un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> addVariant(
            @PathVariable UUID id,
            @Valid @RequestBody VariantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Variante ajoutée",
                        productService.addVariantToProduct(id, request)));
    }

    // PUT /api/products/{id}/variants/{variantId}
    @PutMapping("/{id}/variants/{variantId}")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Modifier une variante")
    public ResponseEntity<ApiResponse<ProductResponse>> updateVariant(
            @PathVariable UUID id,
            @PathVariable UUID variantId,
            @Valid @RequestBody VariantRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Variante modifiée",
                productService.updateVariant(id, variantId, request)));
    }

    // ----------------------------------------------------------
    // Images produit
    // ----------------------------------------------------------

    // POST /api/products/{id}/images
    @PostMapping("/{id}/images")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Ajouter une image à un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> addImage(
            @PathVariable UUID id,
            @RequestBody AddProductImageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Image ajoutée",
                        productService.addImage(id, request.url(), request.altText(), request.isPrimary(), request.sortOrder())));
    }

    // DELETE /api/products/{id}/images/{imageId}
    @DeleteMapping("/{id}/images/{imageId}")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Supprimer une image d'un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> deleteImage(
            @PathVariable UUID id,
            @PathVariable UUID imageId) {
        return ResponseEntity.ok(ApiResponse.ok("Image supprimée", productService.deleteImage(id, imageId)));
    }

    // PATCH /api/products/{id}/images/{imageId}/primary
    @PatchMapping("/{id}/images/{imageId}/primary")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Définir l'image principale d'un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> setPrimaryImage(
            @PathVariable UUID id,
            @PathVariable UUID imageId) {
        return ResponseEntity.ok(ApiResponse.ok("Image principale mise à jour", productService.setPrimaryImage(id, imageId)));
    }

    // PUT /api/products/{id}/images/reorder
    @PutMapping("/{id}/images/reorder")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Réordonner les images d'un produit")
    public ResponseEntity<ApiResponse<ProductResponse>> reorderImages(
            @PathVariable UUID id,
            @RequestBody ReorderProductImagesRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Ordre des images mis à jour",
                productService.reorderImages(id, request.imageIds())));
    }

    // PATCH /api/products/variants/{variantId}/stock
    @PatchMapping("/variants/{variantId}/stock")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Mettre à jour le stock d'une variante")
    public ResponseEntity<ApiResponse<Void>> updateStock(
            @PathVariable UUID variantId,
            @RequestParam int quantity) {
        productService.updateStock(variantId, quantity);
        return ResponseEntity.ok(ApiResponse.ok("Stock mis à jour"));
    }

    // GET /api/products/admin/low-stock
    @GetMapping("/admin/low-stock")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getLowStock() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getLowStockProducts()));
    }

    // GET /api/products/admin/out-of-stock
    @GetMapping("/admin/out-of-stock")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getOutOfStock() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getOutOfStockProducts()));
    }

    public record AddProductImageRequest(String url, String altText, boolean isPrimary, Integer sortOrder) {}
    public record ReorderProductImagesRequest(List<UUID> imageIds) {}
}
