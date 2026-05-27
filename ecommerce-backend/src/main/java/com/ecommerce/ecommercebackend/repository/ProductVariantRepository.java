package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Product;
import com.ecommerce.ecommercebackend.entity.ProductVariant;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {

    List<ProductVariant> findByProductAndIsActiveTrueOrderByColorAscSizeAsc(Product product);

    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    // Décrémenter le stock (thread-safe avec UPDATE)
    @Modifying
    @Query("""
        UPDATE ProductVariant v
        SET v.stockQuantity = v.stockQuantity - :qty
        WHERE v.id = :id AND v.stockQuantity >= :qty
        """)
    int decrementStock(@Param("id") UUID id, @Param("qty") int qty);

    // Incrémenter le stock (retour / annulation)
    @Modifying
    @Query("UPDATE ProductVariant v SET v.stockQuantity = v.stockQuantity + :qty WHERE v.id = :id")
    void incrementStock(@Param("id") UUID id, @Param("qty") int qty);
}