package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.StockMovement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long> {

    /**
     * Returns Stock Movements only when both the Movement
     * and its Product belong to the specified Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT movement
            FROM StockMovement movement
            WHERE movement.shop.id = :shopId
              AND movement.product.shop.id = :shopId
            ORDER BY movement.movementDate DESC,
                     movement.id DESC
            """)
    List<StockMovement>
    findAllByShop_IdOrderByMovementDateDesc(
            @Param("shopId")
            Long shopId
    );

    /**
     * Finds one Stock Movement only when the Movement and
     * its Product belong to the specified Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT movement
            FROM StockMovement movement
            WHERE movement.id = :movementId
              AND movement.shop.id = :shopId
              AND movement.product.shop.id = :shopId
            """)
    Optional<StockMovement>
    findByIdAndShop_Id(
            @Param("movementId")
            Long movementId,

            @Param("shopId")
            Long shopId
    );

    /**
     * Returns movement history for one Product only when
     * both the Product and Movements belong to the Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT movement
            FROM StockMovement movement
            WHERE movement.product.id = :productId
              AND movement.shop.id = :shopId
              AND movement.product.shop.id = :shopId
            ORDER BY movement.movementDate DESC,
                     movement.id DESC
            """)
    List<StockMovement>
    findAllByProduct_IdAndShop_IdOrderByMovementDateDesc(
            @Param("productId")
            Long productId,

            @Param("shopId")
            Long shopId
    );
}