package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    /**
     * Returns only Products belonging to the specified Shop.
     *
     * Category and Supplier are loaded because Product API
     * responses display both relationships.
     */
    @EntityGraph(
            attributePaths = {
                    "category",
                    "supplier"
            }
    )
    List<Product> findAllByShop_IdOrderByNameAsc(
            Long shopId
    );

    /**
     * Finds a Product only when both its ID and Shop
     * ownership match.
     */
    @EntityGraph(
            attributePaths = {
                    "category",
                    "supplier"
            }
    )
    Optional<Product> findByIdAndShop_Id(
            Long productId,
            Long shopId
    );

    /**
     * Performs a tenant-scoped Product search against
     * Product name and SKU.
     */
    @EntityGraph(
            attributePaths = {
                    "category",
                    "supplier"
            }
    )
    @Query("""
            SELECT product
            FROM Product product
            WHERE product.shop.id = :shopId
              AND (
                    LOWER(product.name)
                        LIKE LOWER(
                            CONCAT('%', :keyword, '%')
                        )
                    OR
                    LOWER(product.sku)
                        LIKE LOWER(
                            CONCAT('%', :keyword, '%')
                        )
              )
            ORDER BY product.name ASC
            """)
    List<Product> searchByShopIdAndKeyword(
            @Param("shopId")
            Long shopId,

            @Param("keyword")
            String keyword
    );

    /**
     * Finds one Product by its Shop-scoped SKU.
     */
    @EntityGraph(
            attributePaths = {
                    "category",
                    "supplier"
            }
    )
    Optional<Product> findByShop_IdAndSkuIgnoreCase(
            Long shopId,
            String sku
    );

    /**
     * Checks whether a SKU already exists inside one Shop.
     */
    boolean existsByShop_IdAndSkuIgnoreCase(
            Long shopId,
            String sku
    );

    /**
     * Checks whether another Product inside the same Shop
     * uses a SKU during Product update.
     */
    boolean existsByShop_IdAndSkuIgnoreCaseAndIdNot(
            Long shopId,
            String sku,
            Long productId
    );

    /**
     * Counts Products belonging only to one Shop.
     */
    long countByShop_Id(
            Long shopId
    );
}