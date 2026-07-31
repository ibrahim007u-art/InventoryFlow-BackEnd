package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository
        extends JpaRepository<Inventory, Long> {

    /**
     * Returns Inventory rows belonging only to one Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    List<Inventory> findAllByShop_IdOrderByProduct_NameAsc(
            Long shopId
    );

    /**
     * Finds one Inventory row only when it belongs to the
     * specified Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    Optional<Inventory> findByIdAndShop_Id(
            Long inventoryId,
            Long shopId
    );

    /**
     * Locks an Inventory row for an authenticated-Shop
     * stock-changing transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT inventory
            FROM Inventory inventory
            WHERE inventory.id = :inventoryId
              AND inventory.shop.id = :shopId
              AND inventory.product.shop.id = :shopId
            """)
    Optional<Inventory> findForUpdateByIdAndShopId(
            @Param("inventoryId")
            Long inventoryId,

            @Param("shopId")
            Long shopId
    );

    /**
     * Locks the Inventory row belonging to one Product
     * inside one Shop.
     *
     * Used by SalesService during checkout.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT inventory
            FROM Inventory inventory
            WHERE inventory.product.id = :productId
              AND inventory.shop.id = :shopId
              AND inventory.product.shop.id = :shopId
            """)
    Optional<Inventory> findForUpdateByProductIdAndShopId(
            @Param("productId")
            Long productId,

            @Param("shopId")
            Long shopId
    );

    /**
     * Finds the Inventory row for one Product inside one
     * Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    Optional<Inventory> findByProduct_IdAndShop_Id(
            Long productId,
            Long shopId
    );

    /**
     * Returns low-stock rows belonging only to one Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT inventory
            FROM Inventory inventory
            WHERE inventory.shop.id = :shopId
              AND inventory.product.shop.id = :shopId
              AND inventory.quantity
                    <= inventory.product.minimumStock
            ORDER BY inventory.product.name ASC
            """)
    List<Inventory> findLowStockProductsByShopId(
            @Param("shopId")
            Long shopId
    );

    /**
     * Returns Inventory rows with an exact quantity inside
     * one Shop.
     *
     * Quantity zero is used by the out-of-stock report.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    List<Inventory>
    findAllByShop_IdAndQuantityOrderByProduct_NameAsc(
            Long shopId,
            Integer quantity
    );

    /**
     * Checks whether Inventory exists for one Product in
     * one Shop.
     */
    boolean existsByProduct_IdAndShop_Id(
            Long productId,
            Long shopId
    );

    /**
     * Counts Inventory rows belonging only to one Shop.
     */
    long countByShop_Id(
            Long shopId
    );
}