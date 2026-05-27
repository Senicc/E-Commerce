package com.ecommerce.ecommercebackend.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreatePaymentIntentRequest(
        @NotNull(message = "L'ID de commande est obligatoire")
        UUID orderId,
        String paymentMethodType
) {}