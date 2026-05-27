package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.AddressResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Utilisateurs", description = "Profil et adresses")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Mon profil")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(currentUser)));
    }

    @PatchMapping("/me")
    @Operation(summary = "Modifier mon profil")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Profil mis à jour", userService.updateProfile(request, currentUser)));
    }

    @PatchMapping("/me/password")
    @Operation(summary = "Changer mon mot de passe")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal User currentUser) {
        userService.changePassword(request, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Mot de passe modifié"));
    }

    // ---- Adresses ----

    @GetMapping("/me/addresses")
    @Operation(summary = "Mes adresses de livraison")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getAddresses(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getAddresses(currentUser)));
    }

    @PostMapping("/me/addresses")
    @Operation(summary = "Ajouter une adresse")
    public ResponseEntity<ApiResponse<AddressResponse>> addAddress(
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Adresse ajoutée", userService.addAddress(request, currentUser)));
    }

    @PutMapping("/me/addresses/{addressId}")
    @Operation(summary = "Modifier une adresse")
    public ResponseEntity<ApiResponse<AddressResponse>> updateAddress(
            @PathVariable UUID addressId,
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Adresse modifiée", userService.updateAddress(addressId, request, currentUser)));
    }

    @DeleteMapping("/me/addresses/{addressId}")
    @Operation(summary = "Supprimer une adresse")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable UUID addressId,
            @AuthenticationPrincipal User currentUser) {
        userService.deleteAddress(addressId, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Adresse supprimée"));
    }

    // ---- DTOs internes ----

    public record UserProfileResponse(
        UUID id, String firstName, String lastName,
        String email, String phone, String avatarUrl,
        String role, boolean isEmailVerified,
        java.time.LocalDateTime createdAt
    ) {}

    public record UpdateProfileRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        String phone,
        String avatarUrl
    ) {}

    public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8) String newPassword,
        @NotBlank String confirmPassword
    ) {}

    public record AddressRequest(
        @NotBlank String fullName,
        String phone,
        @NotBlank String street,
        @NotBlank String city,
        String stateProvince,
        String postalCode,
        String country,
        boolean isDefault
    ) {}
}
