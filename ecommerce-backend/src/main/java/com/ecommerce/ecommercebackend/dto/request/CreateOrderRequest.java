package com.ecommerce.ecommercebackend.dto.request;

import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(

        UUID addressId,

        @NotEmpty(message = "Le panier est vide")
        List<OrderItemRequest> items,

        String couponCode,
        String notes
) {
    public record OrderItemRequest(
            @NotNull UUID variantId,
            @Min(1)  int  quantity
    ) {}
}