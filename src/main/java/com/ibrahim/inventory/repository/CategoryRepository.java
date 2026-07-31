package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository
        extends JpaRepository<Category, Long> {

    /**
     * Returns only the Categories owned by the specified
     * Shop.
     *
     * Categories are ordered alphabetically for stable
     * frontend display.
     */
    List<Category> findAllByShop_IdOrderByNameAsc(
            Long shopId
    );

    /**
     * Finds one Category only when both its ID and Shop
     * ownership match.
     *
     * This prevents one Shop from accessing another
     * Shop's Category using a guessed Category ID.
     */
    Optional<Category> findByIdAndShop_Id(
            Long categoryId,
            Long shopId
    );

    /**
     * Loads one Category using its tenant-scoped
     * deterministic name.
     *
     * Used by the demo business-data bootstrap to reuse
     * an existing Category safely during repeated
     * application startups.
     *
     * Database uniqueness is:
     *
     * shop_id + name
     */
    Optional<Category> findByShop_IdAndNameIgnoreCase(
            Long shopId,
            String name
    );

    /**
     * Checks whether the current Shop already contains a
     * Category with the supplied name.
     *
     * Category-name uniqueness is tenant-scoped:
     * shop_id + name.
     */
    boolean existsByShop_IdAndNameIgnoreCase(
            Long shopId,
            String name
    );

    /**
     * Used during Category updates.
     *
     * Checks for another Category in the same Shop with
     * the requested name while excluding the Category
     * currently being updated.
     */
    boolean existsByShop_IdAndNameIgnoreCaseAndIdNot(
            Long shopId,
            String name,
            Long categoryId
    );

    /**
     * Returns the number of Categories belonging only to
     * the specified Shop.
     *
     * Used by the tenant-scoped Dashboard.
     */
    long countByShop_Id(
            Long shopId
    );
}