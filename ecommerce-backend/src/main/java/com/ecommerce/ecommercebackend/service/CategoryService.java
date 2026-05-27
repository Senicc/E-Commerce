package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.controller.CategoryController.CategoryRequest;
import com.ecommerce.ecommercebackend.dto.response.CategoryResponse;
import com.ecommerce.ecommercebackend.entity.Category;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.mapper.CategoryMapper;
import com.ecommerce.ecommercebackend.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SlugService slugService;
    private final CategoryMapper categoryMapper;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getTree() {
        List<Category> categories = categoryRepository.findCategoryTree();
        return categoryMapper.toResponseList(categories);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getRoots() {
        List<Category> categories = categoryRepository.findByParentIsNullAndIsActiveTrueOrderBySortOrderAsc();
        return categoryMapper.toResponseList(categories);
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String slug = request.slug() != null
                ? request.slug()
                : slugService.generate(request.name(), categoryRepository::existsBySlug);

        if (categoryRepository.existsBySlug(slug)) {
            throw new BusinessException("Ce slug est déjà utilisé");
        }

        Category parent = null;
        if (request.parentId() != null) {
            parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie parente introuvable"));
        }

        Category category = Category.builder()
                .name(request.name())
                .slug(slug)
                .description(request.description())
                .imageUrl(request.imageUrl())
                .sortOrder(request.sortOrder() != null ? request.sortOrder() : 0)
                .isActive(true)
                .parent(parent)
                .build();

        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));

        category.setName(request.name());
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        if (request.sortOrder() != null) category.setSortOrder(request.sortOrder());

        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void delete(UUID id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
        category.setActive(false);
        categoryRepository.save(category);
        log.info("Catégorie désactivée : {}", id);
    }
}
