package com.ecommerce.ecommercebackend.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID productId,
        String productName,        
        UUID orderId,
        String authorName,
        String authorAvatarUrl,
        short rating,
        String title,
        String body,
        boolean isVerified,
        boolean isApproved,
        int helpfulCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
