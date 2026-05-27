package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.response.ProductResponse;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.CartItemRepository;
import com.ecommerce.ecommercebackend.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository       cartRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductService           productService;

    // ----------------------------------------------------------
    // Voir le panier
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public CartSummary getCart(User user) {
        List<CartItem> items = cartRepository.findByUserOrderByAddedAtDesc(user);
        List<CartItemInfo> details = items.stream().map(this::toCartItemInfo).toList();
        BigDecimal subtotal = details.stream()
                .map(CartItemInfo::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartSummary(details, subtotal, details.size());
    }

    // ----------------------------------------------------------
    // Ajouter / mettre à jour
    // ----------------------------------------------------------

    @Transactional
    public CartSummary addToCart(User user, UUID variantId, int quantity) {
        if (quantity <= 0) throw new BusinessException("La quantité doit être > 0");

        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variante introuvable"));

        if (!variant.isActive() || !variant.getProduct().isActive()) {
            throw new BusinessException("Ce produit n'est plus disponible");
        }
        if (variant.getStockQuantity() < quantity) {
            throw new BusinessException("Stock insuffisant. Disponible : " + variant.getStockQuantity());
        }

        cartRepository.findByUserAndVariant(user, variant).ifPresentOrElse(
                existing -> {
                    int newQty = existing.getQuantity() + quantity;
                    if (variant.getStockQuantity() < newQty)
                        throw new BusinessException("Stock insuffisant pour cette quantité");
                    existing.setQuantity(newQty);
                    cartRepository.save(existing);
                },
                () -> cartRepository.save(CartItem.builder()
                        .user(user).variant(variant).quantity(quantity).build())
        );

        return getCart(user);
    }

    // ----------------------------------------------------------
    // Modifier la quantité
    // ----------------------------------------------------------

    @Transactional
    public CartSummary updateQuantity(User user, UUID cartItemId, int quantity) {
        CartItem item = cartRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Article introuvable dans le panier"));

        if (!item.getUser().getId().equals(user.getId()))
            throw new BusinessException("Cet article ne vous appartient pas");

        if (quantity <= 0) {
            cartRepository.delete(item);
        } else {
            if (item.getVariant().getStockQuantity() < quantity)
                throw new BusinessException("Stock insuffisant : " + item.getVariant().getStockQuantity());
            item.setQuantity(quantity);
            cartRepository.save(item);
        }
        return getCart(user);
    }

    // ----------------------------------------------------------
    // Supprimer un article
    // ----------------------------------------------------------

    @Transactional
    public CartSummary removeFromCart(User user, UUID cartItemId) {
        CartItem item = cartRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Article introuvable"));
        if (!item.getUser().getId().equals(user.getId()))
            throw new BusinessException("Cet article ne vous appartient pas");
        cartRepository.delete(item);
        return getCart(user);
    }

    // ----------------------------------------------------------
    // Vider le panier
    // ----------------------------------------------------------

    @Transactional
    public void clearCart(User user) {
        cartRepository.deleteAllByUser(user);
    }

    // ----------------------------------------------------------
    // DTOs internes
    // ----------------------------------------------------------

    private CartItemInfo toCartItemInfo(CartItem item) {
        ProductVariant v = item.getVariant();
        BigDecimal price = v.getEffectivePrice();
        return new CartItemInfo(
                item.getId(),
                v.getId(),
                v.getProduct().getName(),
                v.getVariantLabel(),
                v.getImageUrl() != null ? v.getImageUrl() : v.getProduct().getMainImageUrl(),
                price,
                item.getQuantity(),
                price.multiply(BigDecimal.valueOf(item.getQuantity())),
                v.getStockQuantity(),
                v.isInStock()
        );
    }

    public record CartSummary(List<CartItemInfo> items, BigDecimal subtotal, int itemCount) {}

    public record CartItemInfo(
            UUID       cartItemId,
            UUID       variantId,
            String     productName,
            String     variantLabel,
            String     imageUrl,
            BigDecimal unitPrice,
            int        quantity,
            BigDecimal lineTotal,
            int        availableStock,
            boolean    isInStock
    ) {}
}