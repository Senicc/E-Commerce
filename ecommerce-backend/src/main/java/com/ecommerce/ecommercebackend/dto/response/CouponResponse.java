package com.ecommerce.ecommercebackend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CouponResponse(
        UUID id,
        String code,
        String description,
        String discountType,
        BigDecimal discountValue,
        BigDecimal minOrderAmount,
        BigDecimal maxDiscountAmount,
        Integer usageLimit,
        int usageCount,
        boolean isActive,
        LocalDateTime startsAt,
        LocalDateTime expiresAt,
        LocalDateTime createdAt
) {}
