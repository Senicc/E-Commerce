package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Category;
import com.ecommerce.ecommercebackend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    // Catalogue public : actifs uniquement
    Page<Product> findByIsActiveTrueOrderByCreatedAtDesc(Pageable pageable);

    // Par catégorie
    Page<Product> findByCategoryAndIsActiveTrue(Category category, Pageable pageable);

    // Produits en vedette (homepage)
    List<Product> findByIsFeaturedTrueAndIsActiveTrueOrderByCreatedAtDesc();

    // Recherche full-text PostgreSQL
    @Query(value = """
        SELECT * FROM products
        WHERE is_active = true
        AND to_tsvector('french', name || ' ' || COALESCE(description, ''))
            @@ plainto_tsquery('french', :query)
        ORDER BY ts_rank(
            to_tsvector('french', name || ' ' || COALESCE(description, '')),
            plainto_tsquery('french', :query)
        ) DESC
        """, nativeQuery = true)
    Page<Product> searchFullText(@Param("query") String query, Pageable pageable);

    // Filtre avancé (prix, catégorie, marque) — le tri est appliqué via Pageable (Sort) dans ProductService
    @Query("""
        SELECT p FROM Product p
        WHERE p.isActive = true
        AND (:categoryId IS NULL OR p.category.id = :categoryId)
        AND (:brand      IS NULL OR LOWER(p.brand) = LOWER(:brand))
        AND (:minPrice   IS NULL OR p.basePrice >= :minPrice)
        AND (:maxPrice   IS NULL OR p.basePrice <= :maxPrice)
        """)
    Page<Product> findWithFilters(
            @Param("categoryId") UUID categoryId,
            @Param("brand")      String brand,
            @Param("minPrice")   BigDecimal minPrice,
            @Param("maxPrice")   BigDecimal maxPrice,
            Pageable pageable);

    // Stock faible (pour les alertes admin/caissier)
    @Query("""
        SELECT DISTINCT p FROM Product p
        JOIN p.variants v
        WHERE v.isActive = true
        AND v.stockQuantity <= v.lowStockThreshold
        AND v.stockQuantity > 0
        """)
    List<Product> findLowStockProducts();

    // Rupture de stock totale
    @Query("""
        SELECT p FROM Product p
        WHERE p.isActive = true
        AND NOT EXISTS (
            SELECT v FROM ProductVariant v
            WHERE v.product = p AND v.isActive = true AND v.stockQuantity > 0
        )
        """)
    List<Product> findOutOfStockProducts();

    // Marques distinctes pour les filtres
    @Query("SELECT DISTINCT p.brand FROM Product p WHERE p.brand IS NOT NULL AND p.isActive = true ORDER BY p.brand")
    List<String> findAllBrands();

    // Stats admin
    @Query("SELECT COUNT(p) FROM Product p WHERE p.isActive = true")
    long countActive();

    @Modifying
    @Query("UPDATE Product p SET p.totalSold = p.totalSold + :qty WHERE p.id = :id")
    void incrementTotalSold(@Param("id") UUID id, @Param("qty") int qty);
}