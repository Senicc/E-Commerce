package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.LoginRequest;
import com.ecommerce.ecommercebackend.dto.request.RegisterRequest;
import com.ecommerce.ecommercebackend.dto.response.AuthResponse;
import com.ecommerce.ecommercebackend.dto.response.AuthResponse.UserSummary;
import com.ecommerce.ecommercebackend.entity.RefreshToken;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.RefreshTokenRepository;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import com.ecommerce.ecommercebackend.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository        userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService            jwtService;
    private final PasswordEncoder       passwordEncoder;
    private final AuthenticationManager authenticationManager;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    // ----------------------------------------------------------
    // Inscription
    // ----------------------------------------------------------

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("Un compte existe déjà avec cet email");
        }

        User user = User.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(UserRole.CLIENT)
                .isActive(true)
                .isEmailVerified(false)
                .emailVerifyToken(UUID.randomUUID().toString())
                .build();

        userRepository.save(user);
        log.info("Nouvel utilisateur enregistré : {}", user.getEmail());

        // TODO : envoyer email de vérification (EmailService)

        return buildAuthResponse(user);
    }

    // ----------------------------------------------------------
    // Connexion
    // ----------------------------------------------------------

    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (DisabledException e) {
            throw new BusinessException("Votre compte est désactivé. Contactez l'administrateur.");
        } catch (BadCredentialsException e) {
            throw new BusinessException("Email ou mot de passe incorrect");
        }

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        // Mettre à jour la date de dernière connexion
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("Connexion réussie : {} (rôle: {})", user.getEmail(), user.getRole());

        return buildAuthResponse(user);
    }

    // ----------------------------------------------------------
    // Rafraîchissement du token
    // ----------------------------------------------------------

    @Transactional
    public AuthResponse refreshToken(String refreshTokenValue) {
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new BusinessException("Refresh token introuvable"));

        if (!storedToken.isValid()) {
            throw new BusinessException("Refresh token expiré ou révoqué. Veuillez vous reconnecter.");
        }

        if (!jwtService.isRefreshTokenValid(refreshTokenValue)) {
            throw new BusinessException("Refresh token invalide");
        }

        User user = storedToken.getUser();

        // Révoquer l'ancien token et en créer un nouveau (rotation)
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        return buildAuthResponse(user);
    }

    // ----------------------------------------------------------
    // Déconnexion
    // ----------------------------------------------------------

    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public void logoutAllDevices(User user) {
        refreshTokenRepository.revokeAllUserTokens(user);
        log.info("Déconnexion de tous les appareils pour : {}", user.getEmail());
    }

    // ----------------------------------------------------------
    // Vérification email
    // ----------------------------------------------------------

    @Transactional
    public void verifyEmail(String token) {
        User user = userRepository.findByEmailVerifyToken(token)
                .orElseThrow(() -> new BusinessException("Token de vérification invalide ou expiré"));

        user.setEmailVerified(true);
        user.setEmailVerifyToken(null);
        userRepository.save(user);
        log.info("Email vérifié pour : {}", user.getEmail());
    }

    // ----------------------------------------------------------
    // Nettoyage planifié des tokens expirés
    // ----------------------------------------------------------

    @Transactional
    public void cleanupExpiredTokens() {
        refreshTokenRepository.deleteExpiredAndRevokedTokens(LocalDateTime.now());
        log.debug("Nettoyage des refresh tokens expirés effectué");
    }

    // ----------------------------------------------------------
    // Helpers privés
    // ----------------------------------------------------------

    private AuthResponse buildAuthResponse(User user) {
        // Révoquer les anciens tokens et créer un nouveau refresh token
        String accessToken  = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        RefreshToken storedRefreshToken = RefreshToken.builder()
                .user(user)
                .token(refreshToken)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000))
                .build();
        refreshTokenRepository.save(storedRefreshToken);

        UserSummary userSummary = new UserSummary(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRole()
        );

        return AuthResponse.of(accessToken, refreshToken,
                refreshTokenExpiration / 1000, userSummary);
    }
}