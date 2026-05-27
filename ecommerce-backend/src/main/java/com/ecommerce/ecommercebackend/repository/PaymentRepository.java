package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Order;
import com.ecommerce.ecommercebackend.entity.Payment;
import com.ecommerce.ecommercebackend.entity.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByOrder(Order order);

    List<Payment> findByOrderOrderByCreatedAtDesc(Order order);

    Optional<Payment> findByTransactionId(String transactionId);

    Optional<Payment> findByOrderAndStatus(Order order, PaymentStatus status);

    boolean existsByOrderAndStatus(Order order, PaymentStatus status);
}