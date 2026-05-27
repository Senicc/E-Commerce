package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.PageResponse;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import com.ecommerce.ecommercebackend.service.DashboardService;
import com.ecommerce.ecommercebackend.service.DashboardService.AdminDashboard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'CAISSIER')")
@Tag(name = "Admin", description = "Dashboard et gestion des utilisateurs")
public class AdminController {

    private final DashboardService dashboardService;
    private final UserRepository   userRepository;
    private final PasswordEncoder  passwordEncoder;

    // GET /api/admin/dashboard
    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard — statistiques globales")
    public ResponseEntity<ApiResponse<AdminDashboard>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getAdminDashboard()));
    }

    // ---- Gestion utilisateurs ----

    // GET /api/admin/users
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Liste tous les utilisateurs")
    public ResponseEntity<ApiResponse<PageResponse<UserSummary>>> getUsers(
            @RequestParam(required = false) UserRole role,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<User> page = (role != null)
                ? userRepository.findByRole(role, pageable)
                : userRepository.findAll(pageable);
        Page<UserSummary> summaries = page.map(UserSummary::from);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(summaries)));
    }

    // GET /api/admin/users/{id}
    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Détail d'un utilisateur")
    public ResponseEntity<ApiResponse<UserSummary>> getUser(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        return ResponseEntity.ok(ApiResponse.ok(UserSummary.from(user)));
    }

    // POST /api/admin/users  — créer un compte caissier ou admin
    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Créer un compte caissier ou admin")
    public ResponseEntity<ApiResponse<UserSummary>> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("Cet email est déjà utilisé");
        }
        User user = User.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(request.role())
                .isActive(true)
                .isEmailVerified(true)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Compte créé", UserSummary.from(userRepository.save(user))));
    }

    // PATCH /api/admin/users/{id}/toggle-active  — activer / désactiver
    @PatchMapping("/users/{id}/toggle-active")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activer ou désactiver un compte")
    public ResponseEntity<ApiResponse<Void>> toggleActive(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        user.setActive(!user.isActive());
        userRepository.save(user);
        String msg = user.isActive() ? "Compte activé" : "Compte désactivé";
        return ResponseEntity.ok(ApiResponse.ok(msg));
    }

    // PATCH /api/admin/users/{id}/role  — changer le rôle
    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Changer le rôle d'un utilisateur")
    public ResponseEntity<ApiResponse<Void>> changeRole(
            @PathVariable UUID id,
            @RequestParam UserRole role) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        user.setRole(role);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("Rôle mis à jour : " + role));
    }

    // DELETE /api/admin/users/{id}
    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un utilisateur")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable UUID id) {
        if (!userRepository.existsById(id))
            throw new ResourceNotFoundException("Utilisateur introuvable");
        userRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.ok("Utilisateur supprimé"));
    }

    // ---- DTOs internes ----

    /** DTO sécurisé : n'expose JAMAIS passwordHash, tokens ni collections lazy. */
    public record UserSummary(
            UUID          id,
            String        firstName,
            String        lastName,
            String        email,
            String        phone,
            String        avatarUrl,
            UserRole      role,
            boolean       isActive,
            boolean       isEmailVerified,
            LocalDateTime createdAt
    ) {
        public static UserSummary from(User u) {
            return new UserSummary(
                    u.getId(), u.getFirstName(), u.getLastName(),
                    u.getEmail(), u.getPhone(), u.getAvatarUrl(),
                    u.getRole(), u.isActive(), u.isEmailVerified(),
                    u.getCreatedAt()
            );
        }
    }

    public record CreateUserRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email           String email,
        @NotBlank @Size(min = 8)   String password,
        String phone,
        @NotNull UserRole role
    ) {}
}
