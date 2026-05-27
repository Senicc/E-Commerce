package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Order;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByOrderNumber(String orderNumber);

    // Commandes d'un client
    Page<Order> findByCustomerOrderByCreatedAtDesc(User customer, Pageable pageable);

    // Commandes d'un client par statut
    Page<Order> findByCustomerAndStatusOrderByCreatedAtDesc(User customer, OrderStatus status, Pageable pageable);

    // Toutes les commandes (admin)
    @Query("""
        SELECT o FROM Order o
        WHERE (cast(:status as text) IS NULL OR o.status = :status)
        AND (cast(:from as text) IS NULL OR o.createdAt >= :from)
        AND (cast(:to as text) IS NULL OR o.createdAt <= :to)
        ORDER BY o.createdAt DESC
        """)
    Page<Order> findAllFiltered(
            @Param("status") OrderStatus status,
            @Param("from")   LocalDateTime from,
            @Param("to")     LocalDateTime to,
            Pageable pageable);

    // Commandes en attente de traitement (dashboard caissier)
    List<Order> findByStatusInOrderByCreatedAtAsc(List<OrderStatus> statuses);

    // Commandes gérées par un caissier
    Page<Order> findByHandledByOrderByUpdatedAtDesc(User agent, Pageable pageable);

    // --- Stats pour le dashboard admin ---

    @Query("SELECT COUNT(o) FROM Order o WHERE o.status != 'CANCELLED' AND o.createdAt >= :from")
    long countSince(@Param("from") LocalDateTime from);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DELIVERED' AND o.createdAt >= :from")
    BigDecimal sumRevenueSince(@Param("from") LocalDateTime from);

    @Query("""
        SELECT o.status, COUNT(o)
        FROM Order o
        GROUP BY o.status
        """)
    List<Object[]> countByStatus();

    // Chiffre d'affaires par jour (30 derniers jours)
    @Query(value = """
        SELECT DATE(created_at) AS day, SUM(total_amount) AS revenue
        FROM orders
        WHERE status = 'DELIVERED'
        AND created_at >= NOW() - INTERVAL '30 days'
        GROUP BY DATE(created_at)
        ORDER BY day ASC
        """, nativeQuery = true)
    List<Object[]> getDailyRevenueLast30Days();

    // Top produits vendus
    @Query(value = """
        SELECT oi.product_name, SUM(oi.quantity) AS total_qty, SUM(oi.total_price) AS total_revenue
        FROM order_items oi
        JOIN orders o ON oi.order_id = o.id
        WHERE o.status = 'DELIVERED'
        AND o.created_at >= :from
        GROUP BY oi.product_name
        ORDER BY total_qty DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<Object[]> getTopProducts(@Param("from") LocalDateTime from, @Param("limit") int limit);
}