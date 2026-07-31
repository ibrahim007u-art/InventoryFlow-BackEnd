package com.ibrahim.inventory.service;

import com.ibrahim.inventory.dto.CreateCategoryRequest;
import com.ibrahim.inventory.dto.UpdateCategoryRequest;
import com.ibrahim.inventory.entity.Category;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.ResourceConflictException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private static final String CATEGORY_NOT_FOUND =
            "Category Not Found";

    private static final String CATEGORY_NAME_CONFLICT =
            "A Category with this name already exists";

    private static final String CATEGORY_UNIQUE_CONSTRAINT =
            "uk_category_shop_name";

    private final CategoryRepository
            categoryRepository;

    private final CurrentShopService
            currentShopService;

    public CategoryService(
            CategoryRepository categoryRepository,
            CurrentShopService currentShopService
    ) {
        this.categoryRepository =
                categoryRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns only Categories owned by the authenticated
     * user's authoritative Shop.
     */
    public List<Category> getAllCategories() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return categoryRepository
                .findAllByShop_IdOrderByNameAsc(
                        currentShopId
                );
    }

    /**
     * Returns one Category only when it belongs to the
     * authenticated user's Shop.
     *
     * A Category belonging to another Shop is returned
     * as not found.
     */
    public Category getCategoryById(
            Long categoryId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return requireCategory(
                categoryId,
                currentShopId
        );
    }

    /**
     * Creates a Category inside the authenticated user's
     * authoritative Shop.
     *
     * The request cannot select or override the Shop.
     */
    @Transactional
    public Category createCategory(
            CreateCategoryRequest request
    ) {
        CurrentShopService.CurrentShopContext
                currentContext =
                currentShopService
                        .requireCurrentContext();

        Shop currentShop =
                currentContext.shop();

        String normalizedName =
                normalizeName(
                        request.getName()
                );

        validateCreateNameIsAvailable(
                currentShop.getId(),
                normalizedName
        );

        LocalDateTime now =
                LocalDateTime.now();

        Category category =
                new Category();

        category.setShop(
                currentShop
        );

        category.setName(
                normalizedName
        );

        category.setDescription(
                normalizeDescription(
                        request.getDescription()
                )
        );

        category.setCreatedAt(
                now
        );

        category.setUpdatedAt(
                now
        );

        return saveCategory(
                category
        );
    }

    /**
     * Updates a Category only when it belongs to the
     * authenticated user's Shop.
     *
     * Duplicate-name validation excludes the Category
     * currently being updated.
     */
    @Transactional
    public Category updateCategory(
            Long categoryId,
            UpdateCategoryRequest request
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Category category =
                requireCategory(
                        categoryId,
                        currentShopId
                );

        String normalizedName =
                normalizeName(
                        request.getName()
                );

        validateUpdateNameIsAvailable(
                currentShopId,
                normalizedName,
                categoryId
        );

        category.setName(
                normalizedName
        );

        category.setDescription(
                normalizeDescription(
                        request.getDescription()
                )
        );

        category.setUpdatedAt(
                LocalDateTime.now()
        );

        return saveCategory(
                category
        );
    }

    /**
     * Deletes a Category only when it belongs to the
     * authenticated user's Shop.
     *
     * Repository flush forces foreign-key errors to occur
     * inside this transaction so the global exception
     * handler can return the existing 409 response.
     */
    @Transactional
    public void deleteCategory(
            Long categoryId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Category category =
                requireCategory(
                        categoryId,
                        currentShopId
                );

        categoryRepository.delete(
                category
        );

        categoryRepository.flush();
    }

    /**
     * Central tenant-scoped Category lookup.
     */
    private Category requireCategory(
            Long categoryId,
            Long shopId
    ) {
        return categoryRepository
                .findByIdAndShop_Id(
                        categoryId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                CATEGORY_NOT_FOUND
                        )
                );
    }

    /**
     * Validates Category-name uniqueness during creation.
     *
     * The same name may exist in different Shops.
     */
    private void validateCreateNameIsAvailable(
            Long shopId,
            String categoryName
    ) {
        boolean duplicateExists =
                categoryRepository
                        .existsByShop_IdAndNameIgnoreCase(
                                shopId,
                                categoryName
                        );

        if (duplicateExists) {
            throw new ResourceConflictException(
                    CATEGORY_NAME_CONFLICT
            );
        }
    }

    /**
     * Validates Category-name uniqueness during update
     * while excluding the current Category.
     */
    private void validateUpdateNameIsAvailable(
            Long shopId,
            String categoryName,
            Long categoryId
    ) {
        boolean duplicateExists =
                categoryRepository
                        .existsByShop_IdAndNameIgnoreCaseAndIdNot(
                                shopId,
                                categoryName,
                                categoryId
                        );

        if (duplicateExists) {
            throw new ResourceConflictException(
                    CATEGORY_NAME_CONFLICT
            );
        }
    }

    /**
     * Uses saveAndFlush so the database tenant-scoped
     * unique constraint is checked before this service
     * method finishes.
     *
     * The repository pre-check provides a friendly error.
     * The database constraint protects against concurrent
     * requests creating the same name simultaneously.
     */
    private Category saveCategory(
            Category category
    ) {
        try {
            return categoryRepository
                    .saveAndFlush(
                            category
                    );

        } catch (
                DataIntegrityViolationException exception
        ) {
            if (
                    isCategoryNameConstraintViolation(
                            exception
                    )
            ) {
                throw new ResourceConflictException(
                        CATEGORY_NAME_CONFLICT
                );
            }

            throw exception;
        }
    }

    /**
     * Detects only the Category tenant-name unique
     * constraint.
     *
     * Other data-integrity failures are not incorrectly
     * converted into duplicate-name errors.
     */
    private boolean isCategoryNameConstraintViolation(
            DataIntegrityViolationException exception
    ) {
        Throwable mostSpecificCause =
                exception.getMostSpecificCause();

        if (
                mostSpecificCause == null
                        || mostSpecificCause
                        .getMessage() == null
        ) {
            return false;
        }

        String databaseMessage =
                mostSpecificCause
                        .getMessage()
                        .toLowerCase(
                                Locale.ROOT
                        );

        return databaseMessage.contains(
                CATEGORY_UNIQUE_CONSTRAINT
                        .toLowerCase(
                                Locale.ROOT
                        )
        );
    }

    private String normalizeName(
            String name
    ) {
        return name.trim();
    }

    private String normalizeDescription(
            String description
    ) {
        if (description == null) {
            return null;
        }

        String normalizedDescription =
                description.trim();

        return normalizedDescription.isEmpty()
                ? null
                : normalizedDescription;
    }
}