package com.ecommerce.ecommercebackend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ProductResponse(
        UUID            id,
        String          name,
        String          slug,
        String          description,
        String          shortDesc,
        BigDecimal      basePrice,
        BigDecimal      comparePrice,
        String          brand,
        String          mainImageUrl,
        boolean         isActive,
        boolean         isFeatured,
        boolean         isOnSale,
        BigDecimal      avgRating,
        int             reviewCount,
        int             totalStock,
        Set<String>     tags,
        CategoryInfo    category,
        List<VariantInfo>  variants,
        List<ImageInfo>    images,
        LocalDateTime   createdAt
) {
    public record CategoryInfo(UUID id, String name, String slug) {}

    public record VariantInfo(
            UUID       id,
            String     sku,
            String     color,
            String     size,
            String     material,
            BigDecimal effectivePrice,
            int        stockQuantity,
            int        lowStockThreshold,
            boolean    isInStock,
            boolean    isLowStock,
            String     imageUrl,
            boolean    isActive
    ) {}

    public record ImageInfo(UUID id, String url, String altText, boolean isPrimary) {}
}