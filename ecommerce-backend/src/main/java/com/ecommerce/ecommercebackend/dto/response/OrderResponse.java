package com.ecommerce.ecommercebackend.dto.response;

import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.entity.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID            id,
        String          orderNumber,
        OrderStatus     status,
        CustomerInfo    customer,
        AddressInfo     shippingAddress,
        List<ItemInfo>  items,
        BigDecimal      subtotal,
        BigDecimal      shippingCost,
        BigDecimal      discountAmount,
        BigDecimal      taxAmount,
        BigDecimal      totalAmount,
        String          couponCode,
        PaymentInfo     lastPayment,
        String          notes,
        LocalDateTime   shippedAt,
        LocalDateTime   deliveredAt,
        LocalDateTime   createdAt,
        LocalDateTime   updatedAt
) {
    public record CustomerInfo(UUID id, String fullName, String email, String phone) {}

    public record AddressInfo(
            String fullName, String street, String city,
            String postalCode, String country
    ) {}

    public record ItemInfo(
            UUID       variantId,
            String     productName,
            String     variantInfo,
            String     sku,
            int        quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice,
            String     imageUrl
    ) {}

    public record PaymentInfo(
            UUID          id,
            String        provider,
            BigDecimal    amount,
            PaymentStatus status,
            LocalDateTime paidAt
    ) {}
}