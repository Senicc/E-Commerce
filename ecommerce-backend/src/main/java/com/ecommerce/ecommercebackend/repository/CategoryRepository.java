package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    // Catégories racines (sans parent), actives
    List<Category> findByParentIsNullAndIsActiveTrueOrderBySortOrderAsc();

    // Sous-catégories d'une catégorie parente
    List<Category> findByParentAndIsActiveTrueOrderBySortOrderAsc(Category parent);

    // Arbre complet (racines + enfants) en une seule requête
    @Query("""
        SELECT c FROM Category c
        LEFT JOIN FETCH c.children
        WHERE c.parent IS NULL AND c.isActive = true
        ORDER BY c.sortOrder ASC
        """)
    List<Category> findCategoryTree();
}