package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.security.JwtService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtService — Tests unitaires")
class JwtServiceTest {

    JwtService jwtService;

    // Clé Base64 de 64 chars pour les tests
    private static final String TEST_SECRET =
        "dGVzdC1zZWNyZXQta2V5LW1pbmltdW0tMjU2LWJpdHMtZm9yLXVuaXQtdGVzdA==";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey",              TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration",  900_000L);
        ReflectionTestUtils.setField(jwtService, "refreshTokenExpiration", 604_800_000L);
    }

    private User buildUser() {
        User u = User.builder()
            .firstName("Alice").lastName("D")
            .email("alice@test.mg")
            .role(UserRole.CLIENT)
            .isActive(true)
            .build();
        ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
        return u;
    }

    @Test
    @DisplayName("generateAccessToken → token non null et valide")
    void generateAccessToken_notNull() {
        User user = buildUser();
        String token = jwtService.generateAccessToken(user);
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("extractUserId → retourne l'UUID correct")
    void extractUserId_correct() {
        User user = buildUser();
        UUID expected = (UUID) ReflectionTestUtils.getField(user, "id");

        String token = jwtService.generateAccessToken(user);
        String extracted = jwtService.extractUserId(token);

        assertThat(extracted).isEqualTo(expected.toString());
    }

    @Test
    @DisplayName("extractRole → retourne le rôle correct")
    void extractRole_correct() {
        User user = buildUser();
        String token = jwtService.generateAccessToken(user);
        assertThat(jwtService.extractRole(token)).isEqualTo("CLIENT");
    }

    @Test
    @DisplayName("isTokenValid → true pour un token valide")
    void isTokenValid_true() {
        User user = buildUser();
        String token = jwtService.generateAccessToken(user);
        assertThat(jwtService.isTokenValid(token, user)).isTrue();
    }

    @Test
    @DisplayName("isTokenValid → false pour un token avec mauvais userId")
    void isTokenValid_wrongUser() {
        User user1 = buildUser();
        User user2 = buildUser(); // id différent

        String token = jwtService.generateAccessToken(user1);
        assertThat(jwtService.isTokenValid(token, user2)).isFalse();
    }

    @Test
    @DisplayName("generateRefreshToken → type REFRESH")
    void generateRefreshToken_typeRefresh() {
        User user = buildUser();
        String token = jwtService.generateRefreshToken(user);
        assertThat(jwtService.extractTokenType(token)).isEqualTo("REFRESH");
        assertThat(jwtService.isRefreshTokenValid(token)).isTrue();
    }

    @Test
    @DisplayName("isTokenExpired → false pour un token frais")
    void isTokenExpired_false() {
        User user = buildUser();
        String token = jwtService.generateAccessToken(user);
        assertThat(jwtService.isTokenExpired(token)).isFalse();
    }
}
