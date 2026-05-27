package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.repository.OrderRepository;
import com.ecommerce.ecommercebackend.repository.ProductRepository;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderRepository   orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository    userRepository;

    @Transactional(readOnly = true)
    public AdminDashboard getAdminDashboard() {
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);
        LocalDateTime last30Days   = LocalDateTime.now().minusDays(30);

        long   ordersThisMonth   = orderRepository.countSince(startOfMonth);
        BigDecimal revenueMonth  = orderRepository.sumRevenueSince(startOfMonth);
        BigDecimal revenueLast30 = orderRepository.sumRevenueSince(last30Days);
        long   activeProducts    = productRepository.countActive();
        long   lowStockCount     = productRepository.findLowStockProducts().size();

        // Répartition par statut
        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        for (Object[] row : orderRepository.countByStatus()) {
            ordersByStatus.put(row[0].toString(), (Long) row[1]);
        }

        // Revenu par jour (30 derniers jours)
        Map<String, BigDecimal> dailyRevenue = new LinkedHashMap<>();
        for (Object[] row : orderRepository.getDailyRevenueLast30Days()) {
            dailyRevenue.put(row[0].toString(), (BigDecimal) row[1]);
        }

        // Top 10 produits
        List<TopProduct> topProducts = orderRepository.getTopProducts(last30Days, 10).stream()
                .map(row -> new TopProduct(
                        (String) row[0],
                        ((Number) row[1]).intValue(),
                        (BigDecimal) row[2]))
                .toList();

        // Alertes stock
        List<String> stockAlerts = productRepository.findLowStockProducts().stream()
                .map(p -> p.getName() + " — stock faible").toList();

        return new AdminDashboard(
                ordersThisMonth, revenueMonth, revenueLast30,
                activeProducts, lowStockCount,
                ordersByStatus, dailyRevenue, topProducts, stockAlerts
        );
    }

    // ---- DTOs ----

    public record AdminDashboard(
            long                     ordersThisMonth,
            BigDecimal               revenueThisMonth,
            BigDecimal               revenueLast30Days,
            long                     activeProducts,
            long                     lowStockProducts,
            Map<String, Long>        ordersByStatus,
            Map<String, BigDecimal>  dailyRevenue,
            List<TopProduct>         topProducts,
            List<String>             stockAlerts
    ) {}

    public record TopProduct(String name, int qtySold, BigDecimal revenue) {}
}