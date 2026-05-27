package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.ProductRequest;
import com.ecommerce.ecommercebackend.dto.request.VariantRequest;
import com.ecommerce.ecommercebackend.dto.response.ProductResponse;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.HashSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository        productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository   productImageRepository;
    private final CategoryRepository       categoryRepository;
    private final SlugService              slugService;

    // ----------------------------------------------------------
    // Lecture publique
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAll(Pageable pageable) {
        return productRepository.findByIsActiveTrueOrderByCreatedAtDesc(pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + slug));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String query, Pageable pageable) {
        if (query == null || query.isBlank()) return getAll(pageable);
        return productRepository.searchFullText(query.trim(), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> filter(UUID categoryId, String brand,
                                        BigDecimal minPrice, BigDecimal maxPrice,
                                        String sort, Pageable pageable) {
        Sort sortSpec = resolveCatalogSort(sort);
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sortSpec);
        return productRepository.findWithFilters(categoryId, brand, minPrice, maxPrice, sorted)
                .map(this::toResponse);
    }

    /** Tri catalogue : évite les ORDER BY CASE multiples en JPQL (souvent invalides / instables). */
    private Sort resolveCatalogSort(String sort) {
        String key = (sort == null || sort.isBlank()) ? "newest" : sort.trim();
        return switch (key) {
            case "price_asc" -> Sort.by("basePrice").ascending();
            case "price_desc" -> Sort.by("basePrice").descending();
            case "rating" -> Sort.by("avgRating").descending();
            case "popular" -> Sort.by("totalSold").descending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> Sort.by("createdAt").descending();
        };
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getFeatured() {
        return productRepository.findByIsFeaturedTrueAndIsActiveTrueOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<String> getBrands() {
        return productRepository.findAllBrands();
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getByCategory(String categorySlug, Pageable pageable) {
        Category category = categoryRepository.findBySlug(categorySlug)
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
        return productRepository.findByCategoryAndIsActiveTrue(category, pageable)
                .map(this::toResponse);
    }

    // ----------------------------------------------------------
    // Création
    // ----------------------------------------------------------

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = null;
        if (request.categoryId() != null) {
            category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
        }

        String slug = slugService.generate(request.name(), productRepository::existsBySlug);

        Product product = Product.builder()
                .name(request.name())
                .slug(slug)
                .description(request.description())
                .shortDesc(request.shortDesc())
                .basePrice(request.basePrice())
                .comparePrice(request.comparePrice())
                .costPrice(request.costPrice())
                .brand(request.brand())
                .mainImageUrl(request.mainImageUrl())
                .category(category)
                .isActive(request.isActive())
                .isFeatured(request.isFeatured())
                .tags(request.tags() != null ? request.tags() : java.util.Collections.emptySet())
                .build();
        productRepository.save(product);

        // Créer les variantes
        if (request.variants() != null) {
            request.variants().forEach(vr -> addVariant(product, vr));
        }

        log.info("Produit créé : {} ({})", product.getName(), product.getId());
        return toResponse(product);
    }

    // ----------------------------------------------------------
    // Modification
    // ----------------------------------------------------------

    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = findOrThrow(id);

        if (request.categoryId() != null) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
            product.setCategory(category);
        }

        // Mettre à jour le slug uniquement si le nom change
        if (!product.getName().equals(request.name())) {
            product.setSlug(slugService.generate(request.name(), productRepository::existsBySlug));
        }

        product.setName(request.name());
        product.setDescription(request.description());
        product.setShortDesc(request.shortDesc());
        product.setBasePrice(request.basePrice());
        product.setComparePrice(request.comparePrice());
        product.setCostPrice(request.costPrice());
        product.setBrand(request.brand());
        product.setMainImageUrl(request.mainImageUrl());
        product.setActive(request.isActive());
        product.setFeatured(request.isFeatured());
        if (request.tags() != null) product.setTags(request.tags());

        productRepository.save(product);

        // Mettre à jour les variantes si fournies
        if (request.variants() != null && !request.variants().isEmpty()) {
            for (VariantRequest vr : request.variants()) {
                // Si la variante a un SKU existant, on la met à jour
                product.getVariants().stream()
                        .filter(v -> v.getSku().equals(vr.sku()))
                        .findFirst()
                        .ifPresentOrElse(v -> {
                            v.setStockQuantity(vr.stockQuantity());
                            v.setPriceOverride(vr.priceOverride());
                            v.setColor(vr.color());
                            v.setSize(vr.size());
                            v.setMaterial(vr.material());
                            v.setLowStockThreshold(vr.lowStockThreshold() != null ? vr.lowStockThreshold() : 5);
                            variantRepository.save(v);
                        }, () -> {
                            // Sinon on pourrait en créer une nouvelle, mais restons prudents
                            log.warn("Variante avec SKU {} non trouvée pour le produit {}", vr.sku(), id);
                        });
            }
        }

        log.info("Produit modifié : {}", id);
        return toResponse(product);
    }

    // ----------------------------------------------------------
    // Gestion des variantes
    // ----------------------------------------------------------

    @Transactional
    public ProductResponse addVariantToProduct(UUID productId, VariantRequest request) {
        Product product = findOrThrow(productId);
        addVariant(product, request);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateVariant(UUID productId, UUID variantId, VariantRequest request) {
        findOrThrow(productId);
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variante introuvable"));

        if (!variant.getSku().equals(request.sku()) && variantRepository.existsBySku(request.sku())) {
            throw new BusinessException("Ce SKU est déjà utilisé : " + request.sku());
        }

        variant.setSku(request.sku());
        variant.setColor(request.color());
        variant.setSize(request.size());
        variant.setMaterial(request.material());
        variant.setWeightGrams(request.weightGrams());
        variant.setPriceOverride(request.priceOverride());
        variant.setStockQuantity(request.stockQuantity());
        variant.setLowStockThreshold(request.lowStockThreshold() != null ? request.lowStockThreshold() : 5);
        variant.setImageUrl(request.imageUrl());
        variant.setBarcode(request.barcode());
        variant.setActive(request.isActive());
        variantRepository.save(variant);

        return toResponse(findOrThrow(productId));
    }

    @Transactional
    public void updateStock(UUID variantId, int newQuantity) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variante introuvable"));
        if (newQuantity < 0) throw new BusinessException("Le stock ne peut pas être négatif");
        variant.setStockQuantity(newQuantity);
        variantRepository.save(variant);
        log.info("Stock mis à jour : variante {} → {}", variantId, newQuantity);
    }

    @Transactional
    public void deleteProduct(UUID id) {
        Product product = findOrThrow(id);
        product.setActive(false);   // soft delete
        productRepository.save(product);
        log.info("Produit désactivé (soft delete) : {}", id);
    }

    // ----------------------------------------------------------
    // Gestion des images produit
    // ----------------------------------------------------------

    @Transactional
    public ProductResponse addImage(UUID productId, String url, String altText, boolean isPrimary, Integer sortOrder) {
        if (url == null || url.isBlank()) throw new BusinessException("URL d'image obligatoire");

        Product product = findOrThrow(productId);

        int nextSort = sortOrder != null
                ? sortOrder
                : product.getImages().stream().mapToInt(ProductImage::getSortOrder).max().orElse(-1) + 1;

        ProductImage image = ProductImage.builder()
                .product(product)
                .url(url.trim())
                .altText(altText)
                .sortOrder(nextSort)
                .isPrimary(isPrimary)
                .build();

        if (isPrimary) {
            product.getImages().forEach(i -> i.setPrimary(false));
            product.setMainImageUrl(image.getUrl());
        } else if (product.getMainImageUrl() == null || product.getMainImageUrl().isBlank()) {
            // si aucune image principale définie, on initialise sur la première image ajoutée
            image.setPrimary(true);
            product.setMainImageUrl(image.getUrl());
        }

        product.getImages().add(image);
        productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse deleteImage(UUID productId, UUID imageId) {
        Product product = findOrThrow(productId);
        ProductImage image = productImageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Image introuvable"));

        boolean wasPrimary = image.isPrimary();
        product.getImages().remove(image);
        productImageRepository.delete(image);

        if (wasPrimary) {
            // Rechoisir une image principale si possible
            ProductImage newPrimary = product.getImages().stream()
                    .sorted(java.util.Comparator.comparingInt(ProductImage::getSortOrder))
                    .findFirst()
                    .orElse(null);
            if (newPrimary != null) {
                newPrimary.setPrimary(true);
                product.setMainImageUrl(newPrimary.getUrl());
            } else {
                product.setMainImageUrl(null);
            }
        }

        productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse setPrimaryImage(UUID productId, UUID imageId) {
        Product product = findOrThrow(productId);
        ProductImage image = productImageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Image introuvable"));

        product.getImages().forEach(i -> i.setPrimary(false));
        image.setPrimary(true);
        product.setMainImageUrl(image.getUrl());
        productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse reorderImages(UUID productId, List<UUID> orderedImageIds) {
        Product product = findOrThrow(productId);
        if (orderedImageIds == null || orderedImageIds.isEmpty()) {
            throw new BusinessException("La liste d'images est vide");
        }

        // Vérifier que toutes les images appartiennent au produit
        java.util.Map<UUID, ProductImage> byId = product.getImages().stream()
                .collect(java.util.stream.Collectors.toMap(ProductImage::getId, i -> i));

        for (UUID id : orderedImageIds) {
            if (!byId.containsKey(id)) {
                throw new BusinessException("Image non associée au produit: " + id);
            }
        }

        for (int i = 0; i < orderedImageIds.size(); i++) {
            byId.get(orderedImageIds.get(i)).setSortOrder(i);
        }

        productRepository.save(product);
        return toResponse(product);
    }

    // ----------------------------------------------------------
    // Alertes stock
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts() {
        return productRepository.findLowStockProducts().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getOutOfStockProducts() {
        return productRepository.findOutOfStockProducts().stream().map(this::toResponse).toList();
    }

    // ----------------------------------------------------------
    // Helpers privés
    // ----------------------------------------------------------

    private Product findOrThrow(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + id));
    }

    private void addVariant(Product product, VariantRequest vr) {
        if (variantRepository.existsBySku(vr.sku())) {
            throw new BusinessException("SKU déjà existant : " + vr.sku());
        }
        ProductVariant variant = ProductVariant.builder()
                .product(product)
                .sku(vr.sku())
                .color(vr.color())
                .size(vr.size())
                .material(vr.material())
                .weightGrams(vr.weightGrams())
                .priceOverride(vr.priceOverride())
                .stockQuantity(vr.stockQuantity())
                .lowStockThreshold(vr.lowStockThreshold() != null ? vr.lowStockThreshold() : 5)
                .imageUrl(vr.imageUrl())
                .barcode(vr.barcode())
                .isActive(vr.isActive())
                .build();
        variantRepository.save(variant);
        product.getVariants().add(variant);
    }

    // ----------------------------------------------------------
    // Mapper entité → DTO
    // ----------------------------------------------------------

    public ProductResponse toResponse(Product p) {
        List<ProductResponse.VariantInfo> variants = p.getVariants().stream()
                .filter(ProductVariant::isActive)
                .map(v -> new ProductResponse.VariantInfo(
                        v.getId(), v.getSku(), v.getColor(), v.getSize(), v.getMaterial(),
                        v.getEffectivePrice(), v.getStockQuantity(), v.getLowStockThreshold(),
                        v.isInStock(), v.isLowStock(), v.getImageUrl(), v.isActive()
                )).toList();

        List<ProductResponse.ImageInfo> images = p.getImages().stream()
                .map(i -> new ProductResponse.ImageInfo(i.getId(), i.getUrl(), i.getAltText(), i.isPrimary()))
                .toList();

        ProductResponse.CategoryInfo cat = p.getCategory() != null
                ? new ProductResponse.CategoryInfo(p.getCategory().getId(),
                p.getCategory().getName(), p.getCategory().getSlug())
                : null;

        // Important: detach tags from Hibernate Persistent collection
        var tags = (p.getTags() != null) ? new HashSet<>(p.getTags()) : java.util.Collections.<String>emptySet();

        return new ProductResponse(
                p.getId(), p.getName(), p.getSlug(), p.getDescription(), p.getShortDesc(),
                p.getBasePrice(), p.getComparePrice(), p.getBrand(), p.getMainImageUrl(),
                p.isActive(), p.isFeatured(), p.isOnSale(),
                p.getAvgRating(), p.getReviewCount(), p.getTotalStock(),
                tags, cat, variants, images, p.getCreatedAt()
        );
    }
}