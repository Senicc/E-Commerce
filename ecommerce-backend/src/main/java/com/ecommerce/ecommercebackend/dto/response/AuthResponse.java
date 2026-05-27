package com.ecommerce.ecommercebackend.dto.response;

import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import java.util.UUID;

public record AuthResponse(
        String      accessToken,
        String      refreshToken,
        String      tokenType,
        long        expiresIn,
        UserSummary user
) {
    public record UserSummary(
            UUID     id,
            String   firstName,
            String   lastName,
            String   email,
            String   avatarUrl,
            UserRole role
    ) {}

    // Constructeur utilitaire
    public static AuthResponse of(String accessToken, String refreshToken,
                                  long expiresIn, UserSummary user) {
        return new AuthResponse(accessToken, refreshToken, "Bearer", expiresIn, user);
    }
}