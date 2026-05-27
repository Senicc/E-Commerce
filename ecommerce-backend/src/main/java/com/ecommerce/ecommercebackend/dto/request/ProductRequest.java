package com.ecommerce.ecommercebackend.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// ---- Création / modification produit ----
public record ProductRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 300)
        String name,

        UUID categoryId,

        String description,
        String shortDesc,

        @NotNull @DecimalMin("0.0")
        BigDecimal basePrice,

        BigDecimal comparePrice,
        BigDecimal costPrice,

        @Size(max = 150)
        String brand,

        String mainImageUrl,
        @JsonProperty("isActive")
        boolean isActive,

        @JsonProperty("isFeatured")
        boolean isFeatured,

        Set<String> tags,

        List<VariantRequest> variants
) {}