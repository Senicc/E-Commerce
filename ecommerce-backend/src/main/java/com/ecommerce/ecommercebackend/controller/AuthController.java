package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.LoginRequest;
import com.ecommerce.ecommercebackend.dto.request.RegisterRequest;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.AuthResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Login, register, refresh token")
public class AuthController {

    private final AuthService authService;

    // POST /api/auth/register
    @PostMapping("/register")
    @Operation(summary = "Inscription d'un nouveau client")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Compte créé avec succès", response));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    @Operation(summary = "Connexion (Admin / Caissier / Client)")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Connexion réussie", response));
    }

    // POST /api/auth/refresh
    @PostMapping("/refresh")
    @Operation(summary = "Renouveler l'access token via le refresh token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @RequestParam String refreshToken) {
        AuthResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Token renouvelé", response));
    }

    // POST /api/auth/logout
    @PostMapping("/logout")
    @Operation(summary = "Déconnexion (révoque le refresh token)")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestParam String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Déconnexion réussie"));
    }

    // POST /api/auth/logout-all
    @PostMapping("/logout-all")
    @Operation(summary = "Déconnexion de tous les appareils")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            @AuthenticationPrincipal User currentUser) {
        authService.logoutAllDevices(currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Déconnecté de tous les appareils"));
    }

    // GET /api/auth/verify-email?token=xxx
    @GetMapping("/verify-email")
    @Operation(summary = "Vérification de l'adresse email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
            @RequestParam String token) {
        authService.verifyEmail(token);
        return ResponseEntity.ok(ApiResponse.ok("Email vérifié avec succès"));
    }

    // GET /api/auth/me
    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<MeResponse>> me(
            @AuthenticationPrincipal User currentUser) {
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Non authentifié"));
        }

        return ResponseEntity.ok(ApiResponse.ok(new MeResponse(
                currentUser.getId(),
                currentUser.getFirstName(),
                currentUser.getLastName(),
                currentUser.getEmail(),
                currentUser.getAvatarUrl(),
                currentUser.getRole(),
                currentUser.isEmailVerified(),
                currentUser.getLastLoginAt(),
                currentUser.getCreatedAt()
        )));
    }

    public record MeResponse(
            java.util.UUID id,
            String firstName,
            String lastName,
            String email,
            String avatarUrl,
            com.ecommerce.ecommercebackend.entity.enums.UserRole role,
            boolean isEmailVerified,
            java.time.LocalDateTime lastLoginAt,
            java.time.LocalDateTime createdAt
    ) {}
}
