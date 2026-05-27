package com.ecommerce.ecommercebackend.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        String fullName,
        String phone,
        String street,
        String city,
        String stateProvince,
        String postalCode,
        String country,
        boolean isDefault,
        LocalDateTime createdAt
) {}
