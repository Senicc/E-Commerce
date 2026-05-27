package com.ecommerce.ecommercebackend.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.UUID;

public record VariantRequest(

        @NotBlank(message = "Le SKU est obligatoire")
        @Size(max = 100)
        String sku,

        String color,
        String size,
        String material,
        Integer weightGrams,
        BigDecimal priceOverride,

        @NotNull @Min(0)
        Integer stockQuantity,

        @Min(0)
        Integer lowStockThreshold,

        String imageUrl,
        String barcode,
        @JsonProperty("isActive")
        boolean isActive
) {}