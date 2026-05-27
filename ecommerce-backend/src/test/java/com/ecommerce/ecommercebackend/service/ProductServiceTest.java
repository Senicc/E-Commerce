package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.ProductRequest;
import com.ecommerce.ecommercebackend.dto.response.ProductResponse;
import com.ecommerce.ecommercebackend.entity.Category;
import com.ecommerce.ecommercebackend.entity.Product;
import com.ecommerce.ecommercebackend.entity.ProductVariant;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.CategoryRepository;
import com.ecommerce.ecommercebackend.repository.ProductRepository;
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
@DisplayName("ProductService — Tests unitaires")
class ProductServiceTest {

    @Mock ProductRepository        productRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock CategoryRepository       categoryRepository;
    @Mock SlugService              slugService;

    @InjectMocks ProductService productService;

    // ----------------------------------------------------------------
    // getBySlug
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getBySlug → retourne le produit existant")
    void getBySlug_found() {
        Product product = Product.builder()
            .name("Robe Élégante").slug("robe-elegante")
            .basePrice(new BigDecimal("75000")).isActive(true).build();
        ReflectionTestUtils.setField(product, "id", UUID.randomUUID());

        when(productRepository.findBySlug("robe-elegante")).thenReturn(Optional.of(product));

        ProductResponse response = productService.getBySlug("robe-elegante");

        assertThat(response.name()).isEqualTo("Robe Élégante");
        assertThat(response.slug()).isEqualTo("robe-elegante");
        assertThat(response.basePrice()).isEqualTo(new BigDecimal("75000"));
    }

    @Test
    @DisplayName("getBySlug → lève ResourceNotFoundException si introuvable")
    void getBySlug_notFound() {
        when(productRepository.findBySlug("inexistant")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getBySlug("inexistant"))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // create
    // ----------------------------------------------------------------

    @Test
    @DisplayName("create → génère un slug et sauvegarde le produit")
    void create_success() {
        ProductRequest req = new ProductRequest(
            "Pantalon Slim", null, "Description", null,
            new BigDecimal("45000"), null, null, "Levi's",
            null, true, false, null, null
        );

        when(slugService.generate(eq("Pantalon Slim"), any())).thenReturn("pantalon-slim");
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });

        ProductResponse response = productService.create(req);

        assertThat(response.name()).isEqualTo("Pantalon Slim");
        assertThat(response.slug()).isEqualTo("pantalon-slim");
        assertThat(response.brand()).isEqualTo("Levi's");
        verify(productRepository).save(argThat(p ->
            "Pantalon Slim".equals(p.getName()) && "Levi's".equals(p.getBrand())
        ));
    }

    @Test
    @DisplayName("create → charge la catégorie si categoryId fourni")
    void create_withCategory() {
        UUID catId = UUID.randomUUID();
        Category cat = Category.builder().name("Vêtements").slug("vetements").build();
        ReflectionTestUtils.setField(cat, "id", catId);

        ProductRequest req = new ProductRequest(
            "Chemise", catId, null, null,
            new BigDecimal("30000"), null, null, null,
            null, true, false, null, null
        );

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(cat));
        when(slugService.generate(any(), any())).thenReturn("chemise");
        when(productRepository.save(any())).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });

        ProductResponse response = productService.create(req);

        assertThat(response.category()).isNotNull();
        assertThat(response.category().name()).isEqualTo("Vêtements");
    }

    // ----------------------------------------------------------------
    // updateStock
    // ----------------------------------------------------------------

    @Test
    @DisplayName("updateStock → lève BusinessException pour stock négatif")
    void updateStock_negative() {
        UUID variantId = UUID.randomUUID();
        ProductVariant variant = ProductVariant.builder()
            .sku("TEST-001").stockQuantity(10).build();
        ReflectionTestUtils.setField(variant, "id", variantId);

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> productService.updateStock(variantId, -1))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("négatif");
    }

    @Test
    @DisplayName("updateStock → met à jour le stock correctement")
    void updateStock_success() {
        UUID variantId = UUID.randomUUID();
        ProductVariant variant = ProductVariant.builder()
            .sku("TEST-001").stockQuantity(5).build();
        ReflectionTestUtils.setField(variant, "id", variantId);

        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        productService.updateStock(variantId, 20);

        verify(variantRepository).save(argThat(v -> v.getStockQuantity() == 20));
    }
}
