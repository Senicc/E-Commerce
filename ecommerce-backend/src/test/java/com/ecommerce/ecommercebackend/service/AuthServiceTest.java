package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.LoginRequest;
import com.ecommerce.ecommercebackend.dto.request.RegisterRequest;
import com.ecommerce.ecommercebackend.dto.response.AuthResponse;
import com.ecommerce.ecommercebackend.entity.RefreshToken;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.repository.RefreshTokenRepository;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import com.ecommerce.ecommercebackend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService — Tests unitaires")
class AuthServiceTest {

    @Mock UserRepository         userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock JwtService             jwtService;
    @Mock PasswordEncoder        passwordEncoder;
    @Mock AuthenticationManager  authenticationManager;

    @InjectMocks AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTokenExpiration", 604800000L);
    }

    // ----------------------------------------------------------------
    // INSCRIPTION
    // ----------------------------------------------------------------

    @Test
    @DisplayName("register → crée un compte CLIENT et retourne les tokens")
    void register_success() {
        RegisterRequest req = new RegisterRequest(
            "Alice", "Dupont", "alice@test.mg", "Password@1", "+261320000001"
        );

        when(userRepository.existsByEmail("alice@test.mg")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("$hashed$");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", java.util.UUID.randomUUID());
            return u;
        });
        when(jwtService.generateAccessToken(any())).thenReturn("access_token_mock");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh_token_mock");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.register(req);

        assertThat(response.accessToken()).isEqualTo("access_token_mock");
        assertThat(response.user().role()).isEqualTo(UserRole.CLIENT);
        assertThat(response.user().email()).isEqualTo("alice@test.mg");
        verify(userRepository).save(argThat(u -> u.getRole() == UserRole.CLIENT));
    }

    @Test
    @DisplayName("register → lève BusinessException si email déjà utilisé")
    void register_emailAlreadyExists() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        RegisterRequest req = new RegisterRequest(
            "Bob", "Martin", "bob@test.mg", "Password@1", null
        );

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("déjà");
    }

    // ----------------------------------------------------------------
    // CONNEXION
    // ----------------------------------------------------------------

    @Test
    @DisplayName("login → retourne les tokens pour un utilisateur valide")
    void login_success() {
        User user = User.builder()
            .firstName("Alice").lastName("D").email("alice@test.mg")
            .passwordHash("$hashed$").role(UserRole.CLIENT).isActive(true)
            .build();
        ReflectionTestUtils.setField(user, "id", java.util.UUID.randomUUID());

        when(userRepository.findByEmail("alice@test.mg")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("access_ok");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh_ok");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.login(new LoginRequest("alice@test.mg", "Password@1"));

        assertThat(response.accessToken()).isEqualTo("access_ok");
        assertThat(response.user().email()).isEqualTo("alice@test.mg");
    }

    @Test
    @DisplayName("login → lève BusinessException sur mauvais identifiants")
    void login_badCredentials() {
        doThrow(new BadCredentialsException("bad"))
            .when(authenticationManager).authenticate(any());

        assertThatThrownBy(() -> authService.login(new LoginRequest("x@x.mg", "wrong")))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("incorrect");
    }

    // ----------------------------------------------------------------
    // REFRESH TOKEN
    // ----------------------------------------------------------------

    @Test
    @DisplayName("refreshToken → lève BusinessException si token révoqué")
    void refreshToken_revoked() {
        RefreshToken rt = RefreshToken.builder()
            .token("old_token")
            .revoked(true)
            .expiresAt(java.time.LocalDateTime.now().plusDays(1))
            .build();

        when(refreshTokenRepository.findByToken("old_token")).thenReturn(Optional.of(rt));

        assertThatThrownBy(() -> authService.refreshToken("old_token"))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("révoqué");
    }
}
