package com.ecommerce.ecommercebackend.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentIntentResponse(
        String     clientSecret,        // envoyé au frontend Stripe.js
        String     paymentIntentId,     // pi_xxx
        BigDecimal amount,
        String     currency,
        String     status,
        UUID       orderId,
        String     orderNumber
) {}
