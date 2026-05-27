package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.entity.enums.UserRole;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.repository.CartItemRepository;
import com.ecommerce.ecommercebackend.repository.ProductVariantRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService — Tests unitaires")
class CartServiceTest {

    @Mock CartItemRepository       cartRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock ProductService           productService;

    @InjectMocks CartService cartService;

    private User    customer;
    private Product product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        customer = User.builder().role(UserRole.CLIENT).isActive(true).build();
        ReflectionTestUtils.setField(customer, "id", UUID.randomUUID());

        product = Product.builder().name("Chaussures").basePrice(new BigDecimal("80000")).isActive(true).build();
        ReflectionTestUtils.setField(product, "id", UUID.randomUUID());

        variant = ProductVariant.builder()
            .product(product).sku("SHOE-42").stockQuantity(5).isActive(true).build();
        ReflectionTestUtils.setField(variant, "id", UUID.randomUUID());
    }

    @Test
    @DisplayName("addToCart → ajoute l'article avec la bonne quantité")
    void addToCart_newItem() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserAndVariant(customer, variant)).thenReturn(Optional.empty());
        when(cartRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cartRepository.findByUserOrderByAddedAtDesc(customer)).thenReturn(List.of());

        var summary = cartService.addToCart(customer, variantId, 2);

        verify(cartRepository).save(argThat(item ->
            item.getQuantity() == 2 && item.getVariant().equals(variant)
        ));
    }

    @Test
    @DisplayName("addToCart → lève BusinessException si stock insuffisant")
    void addToCart_insufficientStock() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");
        variant.setStockQuantity(2);

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> cartService.addToCart(customer, variantId, 10))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("Stock insuffisant");
    }

    @Test
    @DisplayName("addToCart → lève BusinessException si produit inactif")
    void addToCart_inactiveProduct() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");
        product.setActive(false);

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> cartService.addToCart(customer, variantId, 1))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("disponible");
    }

    @Test
    @DisplayName("addToCart → lève BusinessException si quantité <= 0")
    void addToCart_zeroQuantity() {
        UUID variantId = (UUID) ReflectionTestUtils.getField(variant, "id");

        assertThatThrownBy(() -> cartService.addToCart(customer, variantId, 0))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("quantité");
    }

    @Test
    @DisplayName("getCart → calcule correctement le sous-total")
    void getCart_subtotal() {
        CartItem item = CartItem.builder()
            .user(customer).variant(variant).quantity(3).build();
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());

        when(cartRepository.findByUserOrderByAddedAtDesc(customer)).thenReturn(List.of(item));

        var summary = cartService.getCart(customer);

        assertThat(summary.subtotal()).isEqualByComparingTo(new BigDecimal("240000")); // 80000 × 3
        assertThat(summary.itemCount()).isEqualTo(1);
    }
}
