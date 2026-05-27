package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.CreateOrderRequest;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.entity.enums.OrderStatus;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService — Tests unitaires")
class OrderServiceTest {

    @Mock OrderRepository          orderRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock CartItemRepository       cartRepository;
    @Mock CouponRepository         couponRepository;
    @Mock UserRepository           userRepository;
    @Mock ProductRepository        productRepository;
    @Mock SimpMessagingTemplate    messagingTemplate;

    @InjectMocks OrderService orderService;

    private User        customer;
    private Address     address;
    private Product     product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        UUID customerId = UUID.randomUUID();
        UUID addressId  = UUID.randomUUID();
        UUID productId  = UUID.randomUUID();
        UUID variantId  = UUID.randomUUID();

        customer = User.builder()
            .firstName("Marie").lastName("R").email("marie@test.mg")
            .role(UserRole.CLIENT).isActive(true).build();
        ReflectionTestUtils.setField(customer, "id", customerId);

        address = Address.builder()
            .fullName("Marie R").street("123 rue A").city("Antananarivo")
            .country("Madagascar").isDefault(true).build();
        ReflectionTestUtils.setField(address, "id", addressId);
        customer.getAddresses().add(address);

        product = Product.builder()
            .name("T-shirt Nike").slug("tshirt-nike")
            .basePrice(new BigDecimal("25000")).isActive(true).build();
        ReflectionTestUtils.setField(product, "id", productId);

        variant = ProductVariant.builder()
            .product(product).sku("NIKE-M-RED")
            .stockQuantity(10).isActive(true).build();
        ReflectionTestUtils.setField(variant, "id", variantId);
    }

    // ----------------------------------------------------------------
    // placeOrder — cas nominal
    // ----------------------------------------------------------------

    @Test
    @DisplayName("placeOrder → crée commande avec stock décrémenté")
    void placeOrder_success() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");
        UUID addressId = (UUID) ReflectionTestUtils.getField(address, "id");

        CreateOrderRequest req = new CreateOrderRequest(
            addressId,
            List.of(new CreateOrderRequest.OrderItemRequest(variantId, 2)),
            null, null
        );

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.decrementStock(variantId, 2)).thenReturn(1);
        when(orderRepository.save(any(com.ecommerce.ecommercebackend.entity.Order.class))).thenAnswer(inv -> {
            com.ecommerce.ecommercebackend.entity.Order o = inv.getArgument(0);
            ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
            o.setOrderNumber("ORD-202506-00001");
            return o;
        });

        var response = orderService.placeOrder(customer, req);

        assertThat(response.orderNumber()).isEqualTo("ORD-202506-00001");
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.totalAmount()).isGreaterThan(BigDecimal.ZERO);
        verify(cartRepository).deleteAllByUser(customer);
        verify(messagingTemplate).convertAndSend(eq("/topic/orders/new"), any(Object.class));
    }

    @Test
    @DisplayName("placeOrder → lève BusinessException si stock insuffisant")
    void placeOrder_insufficientStock() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");
        UUID addressId = (UUID) ReflectionTestUtils.getField(address, "id");

        variant.setStockQuantity(1); // seulement 1 en stock

        CreateOrderRequest req = new CreateOrderRequest(
            addressId,
            List.of(new CreateOrderRequest.OrderItemRequest(variantId, 5)), // demande 5
            null, null
        );

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> orderService.placeOrder(customer, req))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("Stock insuffisant");
    }

    @Test
    @DisplayName("placeOrder → lève BusinessException si variante inactive")
    void placeOrder_inactiveVariant() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");
        UUID addressId = (UUID) ReflectionTestUtils.getField(address, "id");

        variant.setActive(false);

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        CreateOrderRequest req = new CreateOrderRequest(
            addressId,
            List.of(new CreateOrderRequest.OrderItemRequest(variantId, 1)),
            null, null
        );

        assertThatThrownBy(() -> orderService.placeOrder(customer, req))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("disponible");
    }

    // ----------------------------------------------------------------
    // updateStatus — transitions
    // ----------------------------------------------------------------

    @Test
    @DisplayName("updateStatus → transition PENDING → CONFIRMED autorisée")
    void updateStatus_pendingToConfirmed() {
        UUID orderId = UUID.randomUUID();
        com.ecommerce.ecommercebackend.entity.Order order = com.ecommerce.ecommercebackend.entity.Order.builder()
            .customer(customer).status(OrderStatus.PENDING)
            .subtotal(BigDecimal.valueOf(50000))
            .shippingCost(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO)
            .taxAmount(BigDecimal.ZERO)
            .totalAmount(BigDecimal.valueOf(50000))
            .build();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setOrderNumber("ORD-TEST-001");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = orderService.updateStatus(orderId, OrderStatus.CONFIRMED, customer, "OK");

        assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("updateStatus → lève BusinessException pour transition invalide")
    void updateStatus_invalidTransition() {
        UUID orderId = UUID.randomUUID();
        com.ecommerce.ecommercebackend.entity.Order order = com.ecommerce.ecommercebackend.entity.Order.builder()
            .customer(customer).status(OrderStatus.DELIVERED)
            .subtotal(BigDecimal.ZERO).shippingCost(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO).taxAmount(BigDecimal.ZERO)
            .totalAmount(BigDecimal.ZERO).build();
        ReflectionTestUtils.setField(order, "id", orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(orderId, OrderStatus.PENDING, customer, null))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("Transition invalide");
    }

    // ----------------------------------------------------------------
    // cancelByCustomer
    // ----------------------------------------------------------------

    @Test
    @DisplayName("cancelByCustomer → annule si commande PENDING")
    void cancelByCustomer_success() {
        UUID orderId = UUID.randomUUID();
        com.ecommerce.ecommercebackend.entity.Order order = com.ecommerce.ecommercebackend.entity.Order.builder()
            .customer(customer).status(OrderStatus.PENDING)
            .subtotal(BigDecimal.ZERO).shippingCost(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO).taxAmount(BigDecimal.ZERO)
            .totalAmount(BigDecimal.ZERO).build();
        ReflectionTestUtils.setField(order, "id", orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = orderService.cancelByCustomer(orderId, customer, "Changement d'avis");

        assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("cancelByCustomer → lève BusinessException si commande non annulable")
    void cancelByCustomer_notCancellable() {
        UUID orderId = UUID.randomUUID();
        com.ecommerce.ecommercebackend.entity.Order order = com.ecommerce.ecommercebackend.entity.Order.builder()
            .customer(customer).status(OrderStatus.SHIPPED)
            .subtotal(BigDecimal.ZERO).shippingCost(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO).taxAmount(BigDecimal.ZERO)
            .totalAmount(BigDecimal.ZERO).build();
        ReflectionTestUtils.setField(order, "id", orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelByCustomer(orderId, customer, ""))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("ne peut plus être annulée");
    }
}
