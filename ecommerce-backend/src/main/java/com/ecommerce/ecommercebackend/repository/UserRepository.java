package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByEmailVerifyToken(String token);

    Optional<User> findByResetPasswordToken(String token);

    Page<User> findByRole(UserRole role, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.role = 'CAISSIER' AND u.isActive = true")
    java.util.List<User> findActiveAgents();
}