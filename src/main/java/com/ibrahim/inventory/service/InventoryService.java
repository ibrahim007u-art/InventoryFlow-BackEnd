package com.ibrahim.inventory.service;

import com.ibrahim.inventory.dto.InventoryValueResponse;
import com.ibrahim.inventory.entity.Inventory;
import com.ibrahim.inventory.entity.Product;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.entity.StockMovement;
import com.ibrahim.inventory.exception.InsufficientStockException;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private static final String INVENTORY_NOT_FOUND =
            "Inventory Not Found";

    private static final String INSUFFICIENT_STOCK =
            "Insufficient Stock";

    private static final String MOVEMENT_TYPE_IN =
            "IN";

    private static final String MOVEMENT_TYPE_OUT =
            "OUT";

    private static final String STOCK_ADDED_NOTE =
            "Stock Added";

    private static final String STOCK_REDUCED_NOTE =
            "Stock Reduced";

    private final InventoryRepository
            inventoryRepository;

    private final StockMovementRepository
            stockMovementRepository;

    private final CurrentShopService
            currentShopService;

    public InventoryService(
            InventoryRepository inventoryRepository,
            StockMovementRepository stockMovementRepository,
            CurrentShopService currentShopService
    ) {
        this.inventoryRepository =
                inventoryRepository;

        this.stockMovementRepository =
                stockMovementRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns Inventory rows belonging only to the
     * authenticated user's authoritative Shop.
     */
    public List<Inventory> getAllInventory() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        List<Inventory> inventories =
                inventoryRepository
                        .findAllByShop_IdOrderByProduct_NameAsc(
                                currentShopId
                        );

        validateInventoryRelationships(
                inventories,
                currentShopId
        );

        return inventories;
    }

    /**
     * Adds stock only to an Inventory row belonging to
     * the authenticated user's Shop.
     *
     * The Inventory update and Stock Movement creation
     * occur inside one transaction.
     */
    @Transactional
    public Inventory addStock(
            Long inventoryId,
            Integer quantity
    ) {
        validatePositiveId(
                inventoryId
        );

        validatePositiveQuantity(
                quantity
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Inventory inventory =
                requireLockedInventory(
                        inventoryId,
                        currentShopId
                );

        validateInventoryRelationship(
                inventory,
                currentShopId
        );

        int updatedQuantity =
                calculateIncreasedQuantity(
                        inventory.getQuantity(),
                        quantity
                );

        LocalDateTime now =
                LocalDateTime.now();

        inventory.setQuantity(
                updatedQuantity
        );

        inventory.setUpdatedAt(
                now
        );

        Inventory updatedInventory =
                inventoryRepository.save(
                        inventory
                );

        createStockMovement(
                inventory,
                MOVEMENT_TYPE_IN,
                quantity,
                STOCK_ADDED_NOTE,
                now
        );

        return updatedInventory;
    }

    /**
     * Reduces stock only from an Inventory row belonging
     * to the authenticated user's Shop.
     *
     * A failed insufficient-stock check creates neither an
     * Inventory update nor a Stock Movement.
     */
    @Transactional
    public Inventory reduceStock(
            Long inventoryId,
            Integer quantity
    ) {
        validatePositiveId(
                inventoryId
        );

        validatePositiveQuantity(
                quantity
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Inventory inventory =
                requireLockedInventory(
                        inventoryId,
                        currentShopId
                );

        validateInventoryRelationship(
                inventory,
                currentShopId
        );

        Integer currentQuantity =
                inventory.getQuantity();

        if (currentQuantity < quantity) {
            throw new InsufficientStockException(
                    INSUFFICIENT_STOCK
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        inventory.setQuantity(
                currentQuantity - quantity
        );

        inventory.setUpdatedAt(
                now
        );

        Inventory updatedInventory =
                inventoryRepository.save(
                        inventory
                );

        createStockMovement(
                inventory,
                MOVEMENT_TYPE_OUT,
                quantity,
                STOCK_REDUCED_NOTE,
                now
        );

        return updatedInventory;
    }

    /**
     * Returns low-stock records belonging only to the
     * authenticated Shop.
     */
    public List<Inventory> getLowStockProducts() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        List<Inventory> inventories =
                inventoryRepository
                        .findLowStockProductsByShopId(
                                currentShopId
                        );

        validateInventoryRelationships(
                inventories,
                currentShopId
        );

        return inventories;
    }

    /**
     * Returns out-of-stock records belonging only to the
     * authenticated Shop.
     */
    public List<Inventory> getOutOfStockProducts() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        List<Inventory> inventories =
                inventoryRepository
                        .findAllByShop_IdAndQuantityOrderByProduct_NameAsc(
                                currentShopId,
                                0
                        );

        validateInventoryRelationships(
                inventories,
                currentShopId
        );

        return inventories;
    }

    /**
     * Calculates Inventory value only from the
     * authenticated Shop's Inventory rows.
     *
     * Formula:
     * product.price × inventory.quantity
     */
    public List<InventoryValueResponse>
    getInventoryValueReport() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        List<Inventory> inventories =
                inventoryRepository
                        .findAllByShop_IdOrderByProduct_NameAsc(
                                currentShopId
                        );

        validateInventoryRelationships(
                inventories,
                currentShopId
        );

        return inventories
                .stream()
                .map(
                        this::toInventoryValueResponse
                )
                .collect(
                        Collectors.toList()
                );
    }

    /**
     * Loads an authenticated-Shop Inventory row using a
     * database write lock.
     */
    private Inventory requireLockedInventory(
            Long inventoryId,
            Long shopId
    ) {
        return inventoryRepository
                .findForUpdateByIdAndShopId(
                        inventoryId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                INVENTORY_NOT_FOUND
                        )
                );
    }

    /**
     * Creates an audit Stock Movement using the same Shop
     * and Product as the locked Inventory row.
     *
     * saveAndFlush also flushes the pending Inventory
     * update. Any failure rolls back both changes.
     */
    private void createStockMovement(
            Inventory inventory,
            String movementType,
            Integer quantity,
            String note,
            LocalDateTime movementTime
    ) {
        StockMovement movement =
                new StockMovement();

        movement.setShop(
                inventory.getShop()
        );

        movement.setProduct(
                inventory.getProduct()
        );

        movement.setType(
                movementType
        );

        movement.setQuantity(
                quantity
        );

        movement.setNote(
                note
        );

        movement.setMovementDate(
                movementTime
        );

        movement.setCreatedAt(
                movementTime
        );

        stockMovementRepository
                .saveAndFlush(
                        movement
                );
    }

    private InventoryValueResponse
    toInventoryValueResponse(
            Inventory inventory
    ) {
        Product product =
                inventory.getProduct();

        BigDecimal price =
                product.getPrice();

        Integer quantity =
                inventory.getQuantity();

        BigDecimal totalValue =
                price.multiply(
                        BigDecimal.valueOf(
                                quantity
                        )
                );

        InventoryValueResponse response =
                new InventoryValueResponse();

        response.setProductName(
                product.getName()
        );

        response.setQuantity(
                quantity
        );

        response.setPrice(
                price
        );

        response.setTotalValue(
                totalValue
        );

        return response;
    }

    /**
     * Verifies that both the Inventory row and its Product
     * belong to the authenticated Shop.
     *
     * This is defence-in-depth against malformed historic
     * or manually edited database relationships.
     */
    private void validateInventoryRelationship(
            Inventory inventory,
            Long expectedShopId
    ) {
        if (inventory == null) {
            throw new IllegalStateException(
                    "Inventory relationship data is missing"
            );
        }

        Shop inventoryShop =
                inventory.getShop();

        Product product =
                inventory.getProduct();

        if (inventoryShop == null
                || inventoryShop.getId() == null
                || !expectedShopId.equals(
                inventoryShop.getId()
        )) {
            throw new IllegalStateException(
                    "Inventory Shop relationship is inconsistent"
            );
        }

        if (product == null
                || product.getId() == null
                || product.getShop() == null
                || product.getShop().getId() == null
                || !expectedShopId.equals(
                product.getShop().getId()
        )) {
            throw new IllegalStateException(
                    "Inventory Product ownership is inconsistent"
            );
        }

        if (inventory.getQuantity() == null
                || inventory.getQuantity() < 0) {
            throw new IllegalStateException(
                    "Inventory quantity is inconsistent"
            );
        }

        if (product.getPrice() == null) {
            throw new IllegalStateException(
                    "Inventory Product price is missing"
            );
        }
    }

    private void validateInventoryRelationships(
            List<Inventory> inventories,
            Long expectedShopId
    ) {
        for (Inventory inventory : inventories) {
            validateInventoryRelationship(
                    inventory,
                    expectedShopId
            );
        }
    }

    /**
     * Prevents Java Integer overflow during stock addition.
     */
    private int calculateIncreasedQuantity(
            Integer currentQuantity,
            Integer addedQuantity
    ) {
        if (currentQuantity == null
                || currentQuantity < 0) {
            throw new IllegalStateException(
                    "Inventory quantity is inconsistent"
            );
        }

        long calculatedQuantity =
                (long) currentQuantity
                        + addedQuantity;

        if (calculatedQuantity
                > Integer.MAX_VALUE) {
            throw new InvalidRequestException(
                    "Resulting stock quantity exceeds the supported limit"
            );
        }

        return (int) calculatedQuantity;
    }

    private void validatePositiveId(
            Long inventoryId
    ) {
        if (inventoryId == null) {
            throw new InvalidRequestException(
                    "Inventory ID is required"
            );
        }

        if (inventoryId <= 0) {
            throw new InvalidRequestException(
                    "Inventory ID must be greater than zero"
            );
        }
    }

    private void validatePositiveQuantity(
            Integer quantity
    ) {
        if (quantity == null) {
            throw new InvalidRequestException(
                    "Stock quantity is required"
            );
        }

        if (quantity <= 0) {
            throw new InvalidRequestException(
                    "Stock quantity must be greater than zero"
            );
        }
    }
}