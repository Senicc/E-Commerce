package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Product;
import com.ecommerce.ecommercebackend.entity.Review;
import com.ecommerce.ecommercebackend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByProductAndIsApprovedTrueOrderByCreatedAtDesc(Product product, Pageable pageable);
    boolean existsByProductAndUserAndOrderId(Product product, User user, UUID orderId);
    Page<Review> findByIsApprovedFalseOrderByCreatedAtAsc(Pageable pageable);
}