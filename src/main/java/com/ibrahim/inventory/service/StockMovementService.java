package com.ibrahim.inventory.service;

import com.ibrahim.inventory.entity.StockMovement;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StockMovementService {

    private static final String PRODUCT_NOT_FOUND =
            "Product Not Found";

    private final StockMovementRepository
            stockMovementRepository;

    private final ProductRepository
            productRepository;

    private final CurrentShopService
            currentShopService;

    public StockMovementService(
            StockMovementRepository stockMovementRepository,
            ProductRepository productRepository,
            CurrentShopService currentShopService
    ) {
        this.stockMovementRepository =
                stockMovementRepository;

        this.productRepository =
                productRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns Stock Movements belonging only to the
     * authenticated user's authoritative Shop.
     */
    public List<StockMovement> getAllMovements() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return stockMovementRepository
                .findAllByShop_IdOrderByMovementDateDesc(
                        currentShopId
                );
    }

    /**
     * Returns movement history for one Product only when
     * that Product belongs to the authenticated Shop.
     *
     * A Product belonging to another Shop is treated as
     * not found, preventing tenant-existence disclosure.
     *
     * A valid Product without movements returns an empty
     * list rather than Product Not Found.
     */
    public List<StockMovement> getByProduct(
            Long productId
    ) {
        validateProductId(
                productId
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        requireProductOwnership(
                productId,
                currentShopId
        );

        return stockMovementRepository
                .findAllByProduct_IdAndShop_IdOrderByMovementDateDesc(
                        productId,
                        currentShopId
                );
    }

    /**
     * Verifies Product ownership before movement history
     * is queried.
     *
     * This distinguishes:
     *
     * valid same-Shop Product with zero movements → []
     * unknown or cross-Shop Product              → 404
     */
    private void requireProductOwnership(
            Long productId,
            Long shopId
    ) {
        productRepository
                .findByIdAndShop_Id(
                        productId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                PRODUCT_NOT_FOUND
                        )
                );
    }

    private void validateProductId(
            Long productId
    ) {
        if (productId == null) {
            throw new InvalidRequestException(
                    "Product ID is required"
            );
        }

        if (productId <= 0) {
            throw new InvalidRequestException(
                    "Product ID must be greater than zero"
            );
        }
    }
}