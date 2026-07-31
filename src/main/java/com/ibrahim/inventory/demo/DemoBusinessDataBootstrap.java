package com.ibrahim.inventory.demo;

import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.CategorySeed;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.DemoShopDataset;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.InvoiceItemSeed;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.InvoiceSeed;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.ProductSeed;
import com.ibrahim.inventory.demo.DemoBusinessDataCatalog.SupplierSeed;
import com.ibrahim.inventory.entity.Category;
import com.ibrahim.inventory.entity.Inventory;
import com.ibrahim.inventory.entity.Product;
import com.ibrahim.inventory.entity.SalesInvoice;
import com.ibrahim.inventory.entity.SalesInvoiceItem;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.entity.StockMovement;
import com.ibrahim.inventory.entity.Supplier;
import com.ibrahim.inventory.repository.CategoryRepository;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.SalesInvoiceItemRepository;
import com.ibrahim.inventory.repository.SalesInvoiceRepository;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import com.ibrahim.inventory.repository.SupplierRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Creates and validates deterministic business data for
 * the approved permanent public-demo Shops.
 *
 * Security and integrity rules:
 * - only Shops marked as demo are processed;
 * - every record is assigned to the authoritative Shop;
 * - deterministic identifiers are reused on restart;
 * - normal customer Shops are never queried or modified;
 * - unexpected or inconsistent demo data stops startup;
 * - no delete or reset operation is performed.
 */
@Component
@Order(30)
public class DemoBusinessDataBootstrap
        implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    DemoBusinessDataBootstrap.class
            );

    private static final String MOVEMENT_TYPE_IN =
            "IN";

    private static final String MOVEMENT_TYPE_OUT =
            "OUT";

    private static final String INITIAL_STOCK_NOTE =
            "Initial Stock";

    private static final String SALE_MOVEMENT_NOTE_PREFIX =
            "Product Sold - ";

    private static final int CATEGORY_CREATED_HOUR =
            0;

    private static final int SUPPLIER_CREATED_HOUR =
            1;

    private static final int PRODUCT_CREATED_HOUR =
            2;

    private static final int INVENTORY_CREATED_HOUR =
            3;

    private static final int OPENING_MOVEMENT_HOUR =
            4;

    private final ShopRepository
            shopRepository;

    private final CategoryRepository
            categoryRepository;

    private final SupplierRepository
            supplierRepository;

    private final ProductRepository
            productRepository;

    private final InventoryRepository
            inventoryRepository;

    private final StockMovementRepository
            stockMovementRepository;

    private final SalesInvoiceRepository
            salesInvoiceRepository;

    private final SalesInvoiceItemRepository
            salesInvoiceItemRepository;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @Value("${app.demo.bootstrap.enabled:false}")
    private boolean bootstrapEnabled;

    public DemoBusinessDataBootstrap(
            ShopRepository shopRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            StockMovementRepository stockMovementRepository,
            SalesInvoiceRepository salesInvoiceRepository,
            SalesInvoiceItemRepository salesInvoiceItemRepository
    ) {
        this.shopRepository =
                shopRepository;

        this.categoryRepository =
                categoryRepository;

        this.supplierRepository =
                supplierRepository;

        this.productRepository =
                productRepository;

        this.inventoryRepository =
                inventoryRepository;

        this.stockMovementRepository =
                stockMovementRepository;

        this.salesInvoiceRepository =
                salesInvoiceRepository;

        this.salesInvoiceItemRepository =
                salesInvoiceItemRepository;
    }

    @Override
    @Transactional
    public void run(
            ApplicationArguments arguments
    ) {
        if (!demoEnabled) {
            LOGGER.info(
                    "Public demo is disabled. "
                            + "Demo business-data bootstrap skipped."
            );

            return;
        }

        if (!bootstrapEnabled) {
            LOGGER.info(
                    "Demo bootstrap is disabled. "
                            + "Existing demo business data was not changed."
            );

            return;
        }

        CreatedCounts totalCounts =
                new CreatedCounts();

        for (
                DemoShopCode shopCode :
                DemoShopCode.values()
        ) {
            CreatedCounts shopCounts =
                    bootstrapDemoShop(
                            shopCode
                    );

            totalCounts.add(
                    shopCounts
            );

            LOGGER.info(
                    "Demo business dataset verified for Shop {}. "
                            + "Created Categories: {}, "
                            + "Suppliers: {}, "
                            + "Products: {}, "
                            + "Inventory rows: {}, "
                            + "Invoices: {}, "
                            + "Invoice items: {}, "
                            + "Stock movements: {}.",
                    shopCode.getCode(),
                    shopCounts.categories,
                    shopCounts.suppliers,
                    shopCounts.products,
                    shopCounts.inventories,
                    shopCounts.invoices,
                    shopCounts.invoiceItems,
                    shopCounts.stockMovements
            );
        }

        LOGGER.info(
                "Demo business-data bootstrap completed safely. "
                        + "Created Categories: {}, "
                        + "Suppliers: {}, "
                        + "Products: {}, "
                        + "Inventory rows: {}, "
                        + "Invoices: {}, "
                        + "Invoice items: {}, "
                        + "Stock movements: {}.",
                totalCounts.categories,
                totalCounts.suppliers,
                totalCounts.products,
                totalCounts.inventories,
                totalCounts.invoices,
                totalCounts.invoiceItems,
                totalCounts.stockMovements
        );
    }

    private CreatedCounts bootstrapDemoShop(
            DemoShopCode shopCode
    ) {
        /*
         * The row lock serializes business bootstrap for
         * this Shop across concurrent application instances.
         */
        Shop shop =
                shopRepository
                        .findDemoShopForUpdateByDemoCode(
                                shopCode.getCode()
                        )
                        .orElseThrow(() ->
                                invalidDataset(
                                        shopCode,
                                        "Approved demo Shop was not found"
                                )
                        );

        validateDemoShop(
                shopCode,
                shop
        );

        DemoShopDataset dataset =
                DemoBusinessDataCatalog
                        .requireDataset(
                                shopCode
                        );

        LocalDateTime baseTime =
                determineBaseTime(
                        dataset
                );

        CreatedCounts counts =
                new CreatedCounts();

        Map<String, Category>
                categoriesByName =
                resolveCategories(
                        shopCode,
                        shop,
                        dataset,
                        baseTime,
                        counts
                );

        Map<String, Supplier>
                suppliersByName =
                resolveSuppliers(
                        shopCode,
                        shop,
                        dataset,
                        baseTime,
                        counts
                );

        Map<String, Product>
                productsBySku =
                resolveProducts(
                        shopCode,
                        shop,
                        dataset,
                        categoriesByName,
                        suppliersByName,
                        baseTime,
                        counts
                );

        Map<String, SalesInvoice>
                existingInvoicesByNumber =
                loadAndValidateExistingInvoices(
                        shopCode,
                        shop,
                        dataset,
                        productsBySku
                );

        Map<String, Integer>
                existingSoldQuantities =
                calculateExistingSoldQuantities(
                        dataset,
                        existingInvoicesByNumber
                );

        Map<String, Inventory>
                inventoriesBySku =
                resolveInventories(
                        shopCode,
                        shop,
                        dataset,
                        productsBySku,
                        existingSoldQuantities,
                        baseTime,
                        counts
                );

        ensureOpeningStockMovements(
                shopCode,
                shop,
                dataset,
                productsBySku,
                baseTime,
                counts
        );

        createMissingInvoices(
                shopCode,
                shop,
                dataset,
                productsBySku,
                inventoriesBySku,
                existingInvoicesByNumber,
                counts
        );

        /*
         * Flush before the final verification so every
         * database constraint has already been evaluated.
         */
        stockMovementRepository.flush();

        validateFinalDataset(
                shopCode,
                shop,
                dataset,
                baseTime
        );

        return counts;
    }

    private Map<String, Category>
    resolveCategories(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            LocalDateTime baseTime,
            CreatedCounts counts
    ) {
        Map<String, Category> categories =
                new LinkedHashMap<>();

        LocalDateTime createdAt =
                baseTime.plusHours(
                        CATEGORY_CREATED_HOUR
                );

        for (
                CategorySeed seed :
                dataset.categories()
        ) {
            Optional<Category> existing =
                    categoryRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    seed.name()
                            );

            Category category;

            if (existing.isPresent()) {
                category =
                        existing.get();

                validateCategory(
                        shopCode,
                        shop,
                        seed,
                        category
                );

            } else {
                category =
                        new Category();

                category.setShop(
                        shop
                );

                category.setName(
                        seed.name()
                );

                category.setDescription(
                        seed.description()
                );

                category.setCreatedAt(
                        createdAt
                );

                category.setUpdatedAt(
                        createdAt
                );

                category =
                        categoryRepository
                                .saveAndFlush(
                                        category
                                );

                counts.categories++;
            }

            categories.put(
                    normalizeKey(
                            seed.name()
                    ),
                    category
            );
        }

        return categories;
    }

    private Map<String, Supplier>
    resolveSuppliers(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            LocalDateTime baseTime,
            CreatedCounts counts
    ) {
        Map<String, Supplier> suppliers =
                new LinkedHashMap<>();

        LocalDateTime createdAt =
                baseTime.plusHours(
                        SUPPLIER_CREATED_HOUR
                );

        for (
                SupplierSeed seed :
                dataset.suppliers()
        ) {
            Optional<Supplier> existing =
                    supplierRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    seed.name()
                            );

            Supplier supplier;

            if (existing.isPresent()) {
                supplier =
                        existing.get();

                validateSupplier(
                        shopCode,
                        shop,
                        seed,
                        supplier
                );

            } else {
                supplier =
                        new Supplier();

                supplier.setShop(
                        shop
                );

                supplier.setName(
                        seed.name()
                );

                supplier.setEmail(
                        seed.email()
                );

                supplier.setPhone(
                        seed.phone()
                );

                supplier.setAddress(
                        seed.address()
                );

                supplier.setCreatedAt(
                        createdAt
                );

                supplier.setUpdatedAt(
                        createdAt
                );

                supplier =
                        supplierRepository
                                .saveAndFlush(
                                        supplier
                                );

                counts.suppliers++;
            }

            suppliers.put(
                    normalizeKey(
                            seed.name()
                    ),
                    supplier
            );
        }

        return suppliers;
    }

    private Map<String, Product>
    resolveProducts(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Category> categoriesByName,
            Map<String, Supplier> suppliersByName,
            LocalDateTime baseTime,
            CreatedCounts counts
    ) {
        Map<String, Product> products =
                new LinkedHashMap<>();

        LocalDateTime createdAt =
                baseTime.plusHours(
                        PRODUCT_CREATED_HOUR
                );

        for (
                ProductSeed seed :
                dataset.products()
        ) {
            Category category =
                    requireCatalogReference(
                            shopCode,
                            categoriesByName,
                            seed.categoryName(),
                            "Category"
                    );

            Supplier supplier =
                    requireCatalogReference(
                            shopCode,
                            suppliersByName,
                            seed.supplierName(),
                            "Supplier"
                    );

            Optional<Product> existing =
                    productRepository
                            .findByShop_IdAndSkuIgnoreCase(
                                    shop.getId(),
                                    seed.sku()
                            );

            Product product;

            if (existing.isPresent()) {
                product =
                        existing.get();

                validateProduct(
                        shopCode,
                        shop,
                        seed,
                        product,
                        category,
                        supplier
                );

            } else {
                product =
                        new Product();

                product.setShop(
                        shop
                );

                product.setName(
                        seed.name()
                );

                product.setDescription(
                        seed.description()
                );

                product.setSku(
                        seed.sku()
                );

                product.setPrice(
                        seed.price()
                );

                product.setMinimumStock(
                        seed.minimumStock()
                );

                product.setCategory(
                        category
                );

                product.setSupplier(
                        supplier
                );

                product.setCreatedAt(
                        createdAt
                );

                product.setUpdatedAt(
                        createdAt
                );

                product =
                        productRepository
                                .saveAndFlush(
                                        product
                                );

                counts.products++;
            }

            products.put(
                    normalizeKey(
                            seed.sku()
                    ),
                    product
            );
        }

        return products;
    }

    private Map<String, SalesInvoice>
    loadAndValidateExistingInvoices(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku
    ) {
        Map<String, InvoiceSeed>
                expectedSeedsByNumber =
                new HashMap<>();

        for (
                InvoiceSeed seed :
                dataset.invoices()
        ) {
            expectedSeedsByNumber.put(
                    normalizeKey(
                            seed.invoiceNumber()
                    ),
                    seed
            );
        }

        List<SalesInvoice> existingInvoices =
                salesInvoiceRepository
                        .findAllByShop_IdOrderByCreatedAtDescIdDesc(
                                shop.getId()
                        );

        Map<String, SalesInvoice>
                existingInvoicesByNumber =
                new LinkedHashMap<>();

        for (
                SalesInvoice invoice :
                existingInvoices
        ) {
            InvoiceSeed seed =
                    expectedSeedsByNumber.get(
                            normalizeKey(
                                    invoice.getInvoiceNumber()
                            )
                    );

            if (seed == null) {
                throw invalidDataset(
                        shopCode,
                        "Unexpected Invoice exists in demo Shop: "
                                + invoice.getInvoiceNumber()
                );
            }

            validateInvoice(
                    shopCode,
                    shop,
                    seed,
                    invoice,
                    productsBySku
            );

            SalesInvoice previous =
                    existingInvoicesByNumber.put(
                            normalizeKey(
                                    seed.invoiceNumber()
                            ),
                            invoice
                    );

            if (previous != null) {
                throw invalidDataset(
                        shopCode,
                        "Duplicate deterministic Invoice exists: "
                                + seed.invoiceNumber()
                );
            }
        }

        return existingInvoicesByNumber;
    }

    private Map<String, Integer>
    calculateExistingSoldQuantities(
            DemoShopDataset dataset,
            Map<String, SalesInvoice>
                    existingInvoicesByNumber
    ) {
        Map<String, Integer> soldQuantities =
                new HashMap<>();

        for (
                InvoiceSeed invoice :
                dataset.invoices()
        ) {
            if (!existingInvoicesByNumber
                    .containsKey(
                            normalizeKey(
                                    invoice.invoiceNumber()
                            )
                    )) {

                continue;
            }

            for (
                    InvoiceItemSeed item :
                    invoice.items()
            ) {
                soldQuantities.merge(
                        normalizeKey(
                                item.productSku()
                        ),
                        item.quantity(),
                        Integer::sum
                );
            }
        }

        return soldQuantities;
    }

    private Map<String, Inventory>
    resolveInventories(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku,
            Map<String, Integer> existingSoldQuantities,
            LocalDateTime baseTime,
            CreatedCounts counts
    ) {
        Map<String, Inventory> inventories =
                new LinkedHashMap<>();

        LocalDateTime createdAt =
                baseTime.plusHours(
                        INVENTORY_CREATED_HOUR
                );

        for (
                ProductSeed seed :
                dataset.products()
        ) {
            Product product =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            seed.sku(),
                            "Product"
                    );

            int soldQuantity =
                    existingSoldQuantities
                            .getOrDefault(
                                    normalizeKey(
                                            seed.sku()
                                    ),
                                    0
                            );

            int expectedQuantity =
                    seed.openingQuantity()
                            - soldQuantity;

            if (expectedQuantity < 0) {
                throw invalidDataset(
                        shopCode,
                        "Existing sales exceed opening stock for SKU "
                                + seed.sku()
                );
            }

            Optional<Inventory> existing =
                    inventoryRepository
                            .findByProduct_IdAndShop_Id(
                                    product.getId(),
                                    shop.getId()
                            );

            Inventory inventory;

            if (existing.isPresent()) {
                inventory =
                        existing.get();

                validateInventory(
                        shopCode,
                        shop,
                        product,
                        inventory,
                        expectedQuantity
                );

            } else {
                if (soldQuantity > 0) {
                    throw invalidDataset(
                            shopCode,
                            "Inventory is missing for a Product "
                                    + "with existing deterministic sales: "
                                    + seed.sku()
                    );
                }

                inventory =
                        new Inventory();

                inventory.setShop(
                        shop
                );

                inventory.setProduct(
                        product
                );

                inventory.setQuantity(
                        seed.openingQuantity()
                );

                inventory.setCreatedAt(
                        createdAt
                );

                inventory.setUpdatedAt(
                        createdAt
                );

                inventory =
                        inventoryRepository
                                .saveAndFlush(
                                        inventory
                                );

                counts.inventories++;
            }

            inventories.put(
                    normalizeKey(
                            seed.sku()
                    ),
                    inventory
            );
        }

        return inventories;
    }

    private void ensureOpeningStockMovements(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku,
            LocalDateTime baseTime,
            CreatedCounts counts
    ) {
        LocalDateTime movementTime =
                baseTime.plusHours(
                        OPENING_MOVEMENT_HOUR
                );

        List<StockMovement> existingMovements =
                new ArrayList<>(
                        stockMovementRepository
                                .findAllByShop_IdOrderByMovementDateDesc(
                                        shop.getId()
                                )
                );

        for (
                ProductSeed seed :
                dataset.products()
        ) {
            Product product =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            seed.sku(),
                            "Product"
                    );

            List<StockMovement> candidates =
                    existingMovements
                            .stream()
                            .filter(movement ->
                                    movement.getProduct() != null
                                            && Objects.equals(
                                            movement
                                                    .getProduct()
                                                    .getId(),
                                            product.getId()
                                    )
                                            && MOVEMENT_TYPE_IN
                                            .equals(
                                                    movement.getType()
                                            )
                                            && INITIAL_STOCK_NOTE
                                            .equals(
                                                    movement.getNote()
                                            )
                            )
                            .toList();

            if (candidates.size() > 1) {
                throw invalidDataset(
                        shopCode,
                        "Duplicate Initial Stock movements exist for SKU "
                                + seed.sku()
                );
            }

            if (candidates.size() == 1) {
                validateMovement(
                        shopCode,
                        shop,
                        product,
                        candidates.getFirst(),
                        MOVEMENT_TYPE_IN,
                        seed.openingQuantity(),
                        INITIAL_STOCK_NOTE,
                        movementTime
                );

                continue;
            }

            StockMovement movement =
                    new StockMovement();

            movement.setShop(
                    shop
            );

            movement.setProduct(
                    product
            );

            movement.setType(
                    MOVEMENT_TYPE_IN
            );

            movement.setQuantity(
                    seed.openingQuantity()
            );

            movement.setNote(
                    INITIAL_STOCK_NOTE
            );

            movement.setMovementDate(
                    movementTime
            );

            movement.setCreatedAt(
                    movementTime
            );

            movement =
                    stockMovementRepository
                            .saveAndFlush(
                                    movement
                            );

            existingMovements.add(
                    movement
            );

            counts.stockMovements++;
        }
    }

    private void createMissingInvoices(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku,
            Map<String, Inventory> inventoriesBySku,
            Map<String, SalesInvoice>
                    existingInvoicesByNumber,
            CreatedCounts counts
    ) {
        for (
                InvoiceSeed seed :
                dataset.invoices()
        ) {
            String invoiceKey =
                    normalizeKey(
                            seed.invoiceNumber()
                    );

            if (existingInvoicesByNumber
                    .containsKey(
                            invoiceKey
                    )) {

                continue;
            }

            lockInvoiceInventories(
                    shopCode,
                    shop,
                    seed,
                    inventoriesBySku
            );

            SalesInvoice invoice =
                    createInvoice(
                            shopCode,
                            shop,
                            seed,
                            productsBySku,
                            inventoriesBySku,
                            counts
                    );

            existingInvoicesByNumber.put(
                    invoiceKey,
                    invoice
            );
        }
    }

    private void lockInvoiceInventories(
            DemoShopCode shopCode,
            Shop shop,
            InvoiceSeed invoice,
            Map<String, Inventory>
                    inventoriesBySku
    ) {
        List<Product> products =
                invoice.items()
                        .stream()
                        .map(item ->
                                requireInventoryProduct(
                                        shopCode,
                                        inventoriesBySku,
                                        item.productSku()
                                )
                        )
                        .distinct()
                        .sorted((left, right) ->
                                left.getId()
                                        .compareTo(
                                                right.getId()
                                        )
                        )
                        .toList();

        for (Product product : products) {
            Inventory lockedInventory =
                    inventoryRepository
                            .findForUpdateByProductIdAndShopId(
                                    product.getId(),
                                    shop.getId()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Inventory lock failed for Product "
                                                    + product.getSku()
                                    )
                            );

            validateInventoryRelationship(
                    shopCode,
                    shop,
                    product,
                    lockedInventory
            );

            inventoriesBySku.put(
                    normalizeKey(
                            product.getSku()
                    ),
                    lockedInventory
            );
        }
    }

    private Product requireInventoryProduct(
            DemoShopCode shopCode,
            Map<String, Inventory> inventoriesBySku,
            String productSku
    ) {
        Inventory inventory =
                inventoriesBySku.get(
                        normalizeKey(
                                productSku
                        )
                );

        if (inventory == null
                || inventory.getProduct() == null) {

            throw invalidDataset(
                    shopCode,
                    "Invoice references missing Inventory for SKU "
                            + productSku
            );
        }

        return inventory.getProduct();
    }

    private SalesInvoice createInvoice(
            DemoShopCode shopCode,
            Shop shop,
            InvoiceSeed seed,
            Map<String, Product> productsBySku,
            Map<String, Inventory> inventoriesBySku,
            CreatedCounts counts
    ) {
        BigDecimal totalAmount =
                calculateInvoiceTotal(
                        shopCode,
                        seed,
                        productsBySku
                );

        SalesInvoice invoice =
                new SalesInvoice();

        invoice.setShop(
                shop
        );

        invoice.setInvoiceNumber(
                seed.invoiceNumber()
        );

        invoice.setCustomerName(
                seed.customerName()
        );

        invoice.setTotalAmount(
                totalAmount
        );

        invoice.setCreatedAt(
                seed.createdAt()
        );

        SalesInvoice savedInvoice =
                salesInvoiceRepository
                        .saveAndFlush(
                                invoice
                        );

        List<SalesInvoiceItem> invoiceItems =
                new ArrayList<>();

        List<Inventory> updatedInventories =
                new ArrayList<>();

        List<StockMovement> movements =
                new ArrayList<>();

        for (
                InvoiceItemSeed itemSeed :
                seed.items()
        ) {
            Product product =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            itemSeed.productSku(),
                            "Product"
                    );

            Inventory inventory =
                    requireCatalogReference(
                            shopCode,
                            inventoriesBySku,
                            itemSeed.productSku(),
                            "Inventory"
                    );

            validateInventoryRelationship(
                    shopCode,
                    shop,
                    product,
                    inventory
            );

            if (inventory.getQuantity()
                    < itemSeed.quantity()) {

                throw invalidDataset(
                        shopCode,
                        "Insufficient deterministic stock for Invoice "
                                + seed.invoiceNumber()
                                + " and SKU "
                                + itemSeed.productSku()
                );
            }

            BigDecimal lineTotal =
                    product.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            itemSeed.quantity()
                                    )
                            );

            SalesInvoiceItem invoiceItem =
                    new SalesInvoiceItem();

            invoiceItem.setInvoice(
                    savedInvoice
            );

            invoiceItem.setProduct(
                    product
            );

            invoiceItem.setQuantity(
                    itemSeed.quantity()
            );

            invoiceItem.setUnitPrice(
                    product.getPrice()
            );

            invoiceItem.setLineTotal(
                    lineTotal
            );

            invoiceItems.add(
                    invoiceItem
            );

            inventory.setQuantity(
                    inventory.getQuantity()
                            - itemSeed.quantity()
            );

            inventory.setUpdatedAt(
                    seed.createdAt()
            );

            updatedInventories.add(
                    inventory
            );

            StockMovement movement =
                    new StockMovement();

            movement.setShop(
                    shop
            );

            movement.setProduct(
                    product
            );

            movement.setType(
                    MOVEMENT_TYPE_OUT
            );

            movement.setQuantity(
                    itemSeed.quantity()
            );

            movement.setNote(
                    SALE_MOVEMENT_NOTE_PREFIX
                            + seed.invoiceNumber()
            );

            movement.setMovementDate(
                    seed.createdAt()
            );

            movement.setCreatedAt(
                    seed.createdAt()
            );

            movements.add(
                    movement
            );
        }

        salesInvoiceItemRepository
                .saveAll(
                        invoiceItems
                );

        inventoryRepository
                .saveAll(
                        updatedInventories
                );

        stockMovementRepository
                .saveAll(
                        movements
                );

        stockMovementRepository.flush();

        counts.invoices++;
        counts.invoiceItems +=
                invoiceItems.size();
        counts.stockMovements +=
                movements.size();

        return savedInvoice;
    }

    private void validateFinalDataset(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            LocalDateTime baseTime
    ) {
        validateFinalCategories(
                shopCode,
                shop,
                dataset
        );

        validateFinalSuppliers(
                shopCode,
                shop,
                dataset
        );

        Map<String, Product>
                productsBySku =
                validateFinalProducts(
                        shopCode,
                        shop,
                        dataset
                );

        validateFinalInventories(
                shopCode,
                shop,
                dataset,
                productsBySku
        );

        validateFinalInvoices(
                shopCode,
                shop,
                dataset,
                productsBySku
        );

        validateFinalMovements(
                shopCode,
                shop,
                dataset,
                baseTime
        );
    }

    private void validateFinalCategories(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset
    ) {
        List<Category> categories =
                categoryRepository
                        .findAllByShop_IdOrderByNameAsc(
                                shop.getId()
                        );

        if (categories.size()
                != dataset.categories().size()) {

            throw invalidDataset(
                    shopCode,
                    "Category count does not match the deterministic catalog"
            );
        }

        for (
                CategorySeed seed :
                dataset.categories()
        ) {
            Category category =
                    categoryRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    seed.name()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Category is missing: "
                                                    + seed.name()
                                    )
                            );

            validateCategory(
                    shopCode,
                    shop,
                    seed,
                    category
            );
        }
    }

    private void validateFinalSuppliers(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset
    ) {
        List<Supplier> suppliers =
                supplierRepository
                        .findAllByShop_IdOrderByNameAsc(
                                shop.getId()
                        );

        if (suppliers.size()
                != dataset.suppliers().size()) {

            throw invalidDataset(
                    shopCode,
                    "Supplier count does not match the deterministic catalog"
            );
        }

        for (
                SupplierSeed seed :
                dataset.suppliers()
        ) {
            Supplier supplier =
                    supplierRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    seed.name()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Supplier is missing: "
                                                    + seed.name()
                                    )
                            );

            validateSupplier(
                    shopCode,
                    shop,
                    seed,
                    supplier
            );
        }
    }

    private Map<String, Product>
    validateFinalProducts(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset
    ) {
        List<Product> products =
                productRepository
                        .findAllByShop_IdOrderByNameAsc(
                                shop.getId()
                        );

        if (products.size()
                != dataset.products().size()) {

            throw invalidDataset(
                    shopCode,
                    "Product count does not match the deterministic catalog"
            );
        }

        Map<String, Category> categories =
                new HashMap<>();

        for (
                CategorySeed categorySeed :
                dataset.categories()
        ) {
            Category category =
                    categoryRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    categorySeed.name()
                            )
                            .orElseThrow();

            categories.put(
                    normalizeKey(
                            categorySeed.name()
                    ),
                    category
            );
        }

        Map<String, Supplier> suppliers =
                new HashMap<>();

        for (
                SupplierSeed supplierSeed :
                dataset.suppliers()
        ) {
            Supplier supplier =
                    supplierRepository
                            .findByShop_IdAndNameIgnoreCase(
                                    shop.getId(),
                                    supplierSeed.name()
                            )
                            .orElseThrow();

            suppliers.put(
                    normalizeKey(
                            supplierSeed.name()
                    ),
                    supplier
            );
        }

        Map<String, Product> productsBySku =
                new LinkedHashMap<>();

        for (
                ProductSeed seed :
                dataset.products()
        ) {
            Product product =
                    productRepository
                            .findByShop_IdAndSkuIgnoreCase(
                                    shop.getId(),
                                    seed.sku()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Product is missing: "
                                                    + seed.sku()
                                    )
                            );

            validateProduct(
                    shopCode,
                    shop,
                    seed,
                    product,
                    requireCatalogReference(
                            shopCode,
                            categories,
                            seed.categoryName(),
                            "Category"
                    ),
                    requireCatalogReference(
                            shopCode,
                            suppliers,
                            seed.supplierName(),
                            "Supplier"
                    )
            );

            productsBySku.put(
                    normalizeKey(
                            seed.sku()
                    ),
                    product
            );
        }

        return productsBySku;
    }

    private void validateFinalInventories(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku
    ) {
        List<Inventory> inventories =
                inventoryRepository
                        .findAllByShop_IdOrderByProduct_NameAsc(
                                shop.getId()
                        );

        if (inventories.size()
                != dataset.products().size()) {

            throw invalidDataset(
                    shopCode,
                    "Inventory count does not match the deterministic catalog"
            );
        }

        Map<String, Integer> soldQuantities =
                calculateAllSoldQuantities(
                        dataset
                );

        for (
                ProductSeed seed :
                dataset.products()
        ) {
            Product product =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            seed.sku(),
                            "Product"
                    );

            Inventory inventory =
                    inventoryRepository
                            .findByProduct_IdAndShop_Id(
                                    product.getId(),
                                    shop.getId()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Inventory is missing for SKU "
                                                    + seed.sku()
                                    )
                            );

            int expectedQuantity =
                    seed.openingQuantity()
                            - soldQuantities
                            .getOrDefault(
                                    normalizeKey(
                                            seed.sku()
                                    ),
                                    0
                            );

            validateInventory(
                    shopCode,
                    shop,
                    product,
                    inventory,
                    expectedQuantity
            );
        }
    }

    private void validateFinalInvoices(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            Map<String, Product> productsBySku
    ) {
        List<SalesInvoice> invoices =
                salesInvoiceRepository
                        .findAllByShop_IdOrderByCreatedAtDescIdDesc(
                                shop.getId()
                        );

        if (invoices.size()
                != dataset.invoices().size()) {

            throw invalidDataset(
                    shopCode,
                    "Invoice count does not match the deterministic catalog"
            );
        }

        for (
                InvoiceSeed seed :
                dataset.invoices()
        ) {
            SalesInvoice invoice =
                    salesInvoiceRepository
                            .findByShop_IdAndInvoiceNumberIgnoreCase(
                                    shop.getId(),
                                    seed.invoiceNumber()
                            )
                            .orElseThrow(() ->
                                    invalidDataset(
                                            shopCode,
                                            "Invoice is missing: "
                                                    + seed.invoiceNumber()
                                    )
                            );

            validateInvoice(
                    shopCode,
                    shop,
                    seed,
                    invoice,
                    productsBySku
            );
        }
    }

    private void validateFinalMovements(
            DemoShopCode shopCode,
            Shop shop,
            DemoShopDataset dataset,
            LocalDateTime baseTime
    ) {
        Map<MovementKey, Integer>
                expectedMovements =
                buildExpectedMovements(
                        dataset,
                        baseTime
                );

        List<StockMovement> actualMovements =
                stockMovementRepository
                        .findAllByShop_IdOrderByMovementDateDesc(
                                shop.getId()
                        );

        Map<MovementKey, Integer>
                actualMovementCounts =
                new HashMap<>();

        for (
                StockMovement movement :
                actualMovements
        ) {
            if (movement.getId() == null) {
                throw invalidDataset(
                        shopCode,
                        "Stock Movement ID is missing"
                );
            }

            requireShopOwnership(
                    shopCode,
                    shop,
                    movement.getShop(),
                    "Stock Movement"
            );

            Product product =
                    movement.getProduct();

            if (product == null
                    || product.getSku() == null) {

                throw invalidDataset(
                        shopCode,
                        "Stock Movement Product is missing"
                );
            }

            requireShopOwnership(
                    shopCode,
                    shop,
                    product.getShop(),
                    "Stock Movement Product"
            );

            MovementKey key =
                    new MovementKey(
                            product.getSku(),
                            movement.getType(),
                            movement.getQuantity(),
                            movement.getNote(),
                            movement.getMovementDate(),
                            movement.getCreatedAt()
                    );

            actualMovementCounts.merge(
                    key,
                    1,
                    Integer::sum
            );
        }

        if (!expectedMovements.equals(
                actualMovementCounts
        )) {
            throw invalidDataset(
                    shopCode,
                    "Stock Movement history does not match "
                            + "the deterministic catalog. "
                            + "Expected "
                            + totalCount(
                            expectedMovements
                    )
                            + " records but found "
                            + actualMovements.size()
            );
        }
    }

    private Map<MovementKey, Integer>
    buildExpectedMovements(
            DemoShopDataset dataset,
            LocalDateTime baseTime
    ) {
        Map<MovementKey, Integer> movements =
                new HashMap<>();

        LocalDateTime openingTime =
                baseTime.plusHours(
                        OPENING_MOVEMENT_HOUR
                );

        for (
                ProductSeed product :
                dataset.products()
        ) {
            addMovement(
                    movements,
                    new MovementKey(
                            product.sku(),
                            MOVEMENT_TYPE_IN,
                            product.openingQuantity(),
                            INITIAL_STOCK_NOTE,
                            openingTime,
                            openingTime
                    )
            );
        }

        for (
                InvoiceSeed invoice :
                dataset.invoices()
        ) {
            for (
                    InvoiceItemSeed item :
                    invoice.items()
            ) {
                addMovement(
                        movements,
                        new MovementKey(
                                item.productSku(),
                                MOVEMENT_TYPE_OUT,
                                item.quantity(),
                                SALE_MOVEMENT_NOTE_PREFIX
                                        + invoice.invoiceNumber(),
                                invoice.createdAt(),
                                invoice.createdAt()
                        )
                );
            }
        }

        return movements;
    }

    private void addMovement(
            Map<MovementKey, Integer> movements,
            MovementKey movement
    ) {
        movements.merge(
                movement,
                1,
                Integer::sum
        );
    }

    private int totalCount(
            Map<MovementKey, Integer> movements
    ) {
        return movements.values()
                .stream()
                .mapToInt(
                        Integer::intValue
                )
                .sum();
    }

    private void validateDemoShop(
            DemoShopCode shopCode,
            Shop shop
    ) {
        if (shop.getId() == null) {
            throw invalidDataset(
                    shopCode,
                    "Demo Shop ID is missing"
            );
        }

        if (!shop.isDemo()) {
            throw invalidDataset(
                    shopCode,
                    "Shop is not marked as demo"
            );
        }

        if (!shopCode.getCode()
                .equals(
                        shop.getDemoCode()
                )) {

            throw invalidDataset(
                    shopCode,
                    "Demo Shop code is inconsistent"
            );
        }

        if (!shopCode.getShopName()
                .equals(
                        shop.getName()
                )) {

            throw invalidDataset(
                    shopCode,
                    "Demo Shop name is inconsistent"
            );
        }

        if (shop.getStatus()
                != ShopStatus.ACTIVE) {

            throw invalidDataset(
                    shopCode,
                    "Demo Shop must remain ACTIVE"
            );
        }
    }

    private void validateCategory(
            DemoShopCode shopCode,
            Shop shop,
            CategorySeed seed,
            Category category
    ) {
        requireEntityId(
                shopCode,
                category.getId(),
                "Category"
        );

        requireShopOwnership(
                shopCode,
                shop,
                category.getShop(),
                "Category"
        );

        requireExactText(
                shopCode,
                seed.name(),
                category.getName(),
                "Category name"
        );

        requireExactText(
                shopCode,
                seed.description(),
                category.getDescription(),
                "Category description"
        );
    }

    private void validateSupplier(
            DemoShopCode shopCode,
            Shop shop,
            SupplierSeed seed,
            Supplier supplier
    ) {
        requireEntityId(
                shopCode,
                supplier.getId(),
                "Supplier"
        );

        requireShopOwnership(
                shopCode,
                shop,
                supplier.getShop(),
                "Supplier"
        );

        requireExactText(
                shopCode,
                seed.name(),
                supplier.getName(),
                "Supplier name"
        );

        requireExactText(
                shopCode,
                seed.email(),
                supplier.getEmail(),
                "Supplier email"
        );

        requireExactText(
                shopCode,
                seed.phone(),
                supplier.getPhone(),
                "Supplier phone"
        );

        requireExactText(
                shopCode,
                seed.address(),
                supplier.getAddress(),
                "Supplier address"
        );
    }

    private void validateProduct(
            DemoShopCode shopCode,
            Shop shop,
            ProductSeed seed,
            Product product,
            Category expectedCategory,
            Supplier expectedSupplier
    ) {
        requireEntityId(
                shopCode,
                product.getId(),
                "Product"
        );

        requireShopOwnership(
                shopCode,
                shop,
                product.getShop(),
                "Product"
        );

        requireExactText(
                shopCode,
                seed.sku(),
                product.getSku(),
                "Product SKU"
        );

        requireExactText(
                shopCode,
                seed.name(),
                product.getName(),
                "Product name"
        );

        requireExactText(
                shopCode,
                seed.description(),
                product.getDescription(),
                "Product description"
        );

        requireMoney(
                shopCode,
                seed.price(),
                product.getPrice(),
                "Product price"
        );

        if (!Objects.equals(
                seed.minimumStock(),
                product.getMinimumStock()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Product minimum stock is inconsistent for SKU "
                            + seed.sku()
            );
        }

        if (product.getCategory() == null
                || !Objects.equals(
                expectedCategory.getId(),
                product.getCategory().getId()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Product Category is inconsistent for SKU "
                            + seed.sku()
            );
        }

        if (product.getSupplier() == null
                || !Objects.equals(
                expectedSupplier.getId(),
                product.getSupplier().getId()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Product Supplier is inconsistent for SKU "
                            + seed.sku()
            );
        }
    }

    private void validateInventory(
            DemoShopCode shopCode,
            Shop shop,
            Product product,
            Inventory inventory,
            int expectedQuantity
    ) {
        requireEntityId(
                shopCode,
                inventory.getId(),
                "Inventory"
        );

        validateInventoryRelationship(
                shopCode,
                shop,
                product,
                inventory
        );

        if (!Objects.equals(
                expectedQuantity,
                inventory.getQuantity()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Inventory quantity is inconsistent for SKU "
                            + product.getSku()
                            + ". Expected "
                            + expectedQuantity
                            + " but found "
                            + inventory.getQuantity()
            );
        }
    }

    private void validateInventoryRelationship(
            DemoShopCode shopCode,
            Shop shop,
            Product product,
            Inventory inventory
    ) {
        requireShopOwnership(
                shopCode,
                shop,
                inventory.getShop(),
                "Inventory"
        );

        if (inventory.getProduct() == null
                || !Objects.equals(
                product.getId(),
                inventory.getProduct().getId()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Inventory Product relationship is inconsistent for SKU "
                            + product.getSku()
            );
        }

        requireShopOwnership(
                shopCode,
                shop,
                inventory.getProduct().getShop(),
                "Inventory Product"
        );

        if (inventory.getQuantity() == null
                || inventory.getQuantity() < 0) {

            throw invalidDataset(
                    shopCode,
                    "Inventory quantity is invalid for SKU "
                            + product.getSku()
            );
        }
    }

    private void validateInvoice(
            DemoShopCode shopCode,
            Shop shop,
            InvoiceSeed seed,
            SalesInvoice invoice,
            Map<String, Product> productsBySku
    ) {
        requireEntityId(
                shopCode,
                invoice.getId(),
                "Invoice"
        );

        requireShopOwnership(
                shopCode,
                shop,
                invoice.getShop(),
                "Invoice"
        );

        requireExactText(
                shopCode,
                seed.invoiceNumber(),
                invoice.getInvoiceNumber(),
                "Invoice number"
        );

        requireExactText(
                shopCode,
                seed.customerName(),
                invoice.getCustomerName(),
                "Invoice customer name"
        );

        requireTime(
                shopCode,
                seed.createdAt(),
                invoice.getCreatedAt(),
                "Invoice creation time"
        );

        requireMoney(
                shopCode,
                calculateInvoiceTotal(
                        shopCode,
                        seed,
                        productsBySku
                ),
                invoice.getTotalAmount(),
                "Invoice total"
        );

        List<SalesInvoiceItem> items =
                salesInvoiceItemRepository
                        .findAllByInvoice_IdAndInvoice_Shop_IdOrderByIdAsc(
                                invoice.getId(),
                                shop.getId()
                        );

        if (items.size()
                != seed.items().size()) {

            throw invalidDataset(
                    shopCode,
                    "Invoice item count is inconsistent for "
                            + seed.invoiceNumber()
            );
        }

        Map<String, SalesInvoiceItem>
                itemsBySku =
                new HashMap<>();

        for (
                SalesInvoiceItem item :
                items
        ) {
            requireEntityId(
                    shopCode,
                    item.getId(),
                    "Invoice Item"
            );

            if (item.getInvoice() == null
                    || !Objects.equals(
                    invoice.getId(),
                    item.getInvoice().getId()
            )) {
                throw invalidDataset(
                        shopCode,
                        "Invoice Item parent relationship is inconsistent for "
                                + seed.invoiceNumber()
                );
            }

            Product product =
                    item.getProduct();

            if (product == null
                    || product.getSku() == null) {

                throw invalidDataset(
                        shopCode,
                        "Invoice Item Product is missing for "
                                + seed.invoiceNumber()
                );
            }

            requireShopOwnership(
                    shopCode,
                    shop,
                    product.getShop(),
                    "Invoice Item Product"
            );

            SalesInvoiceItem previous =
                    itemsBySku.put(
                            normalizeKey(
                                    product.getSku()
                            ),
                            item
                    );

            if (previous != null) {
                throw invalidDataset(
                        shopCode,
                        "Duplicate Invoice Item Product exists for "
                                + seed.invoiceNumber()
                );
            }
        }

        for (
                InvoiceItemSeed itemSeed :
                seed.items()
        ) {
            Product expectedProduct =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            itemSeed.productSku(),
                            "Product"
                    );

            SalesInvoiceItem item =
                    itemsBySku.get(
                            normalizeKey(
                                    itemSeed.productSku()
                            )
                    );

            if (item == null) {
                throw invalidDataset(
                        shopCode,
                        "Invoice Item is missing for Invoice "
                                + seed.invoiceNumber()
                                + " and SKU "
                                + itemSeed.productSku()
                );
            }

            if (!Objects.equals(
                    expectedProduct.getId(),
                    item.getProduct().getId()
            )) {
                throw invalidDataset(
                        shopCode,
                        "Invoice Item Product is inconsistent for "
                                + seed.invoiceNumber()
                );
            }

            if (!Objects.equals(
                    itemSeed.quantity(),
                    item.getQuantity()
            )) {
                throw invalidDataset(
                        shopCode,
                        "Invoice Item quantity is inconsistent for "
                                + seed.invoiceNumber()
                                + " and SKU "
                                + itemSeed.productSku()
                );
            }

            requireMoney(
                    shopCode,
                    expectedProduct.getPrice(),
                    item.getUnitPrice(),
                    "Invoice Item unit price"
            );

            BigDecimal expectedLineTotal =
                    expectedProduct.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            itemSeed.quantity()
                                    )
                            );

            requireMoney(
                    shopCode,
                    expectedLineTotal,
                    item.getLineTotal(),
                    "Invoice Item line total"
            );
        }
    }

    private void validateMovement(
            DemoShopCode shopCode,
            Shop shop,
            Product product,
            StockMovement movement,
            String expectedType,
            Integer expectedQuantity,
            String expectedNote,
            LocalDateTime expectedTime
    ) {
        requireEntityId(
                shopCode,
                movement.getId(),
                "Stock Movement"
        );

        requireShopOwnership(
                shopCode,
                shop,
                movement.getShop(),
                "Stock Movement"
        );

        if (movement.getProduct() == null
                || !Objects.equals(
                product.getId(),
                movement.getProduct().getId()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Stock Movement Product is inconsistent for SKU "
                            + product.getSku()
            );
        }

        requireExactText(
                shopCode,
                expectedType,
                movement.getType(),
                "Stock Movement type"
        );

        if (!Objects.equals(
                expectedQuantity,
                movement.getQuantity()
        )) {
            throw invalidDataset(
                    shopCode,
                    "Stock Movement quantity is inconsistent for SKU "
                            + product.getSku()
            );
        }

        requireExactText(
                shopCode,
                expectedNote,
                movement.getNote(),
                "Stock Movement note"
        );

        requireTime(
                shopCode,
                expectedTime,
                movement.getMovementDate(),
                "Stock Movement date"
        );

        requireTime(
                shopCode,
                expectedTime,
                movement.getCreatedAt(),
                "Stock Movement creation time"
        );
    }

    private BigDecimal calculateInvoiceTotal(
            DemoShopCode shopCode,
            InvoiceSeed invoice,
            Map<String, Product> productsBySku
    ) {
        BigDecimal total =
                BigDecimal.ZERO;

        for (
                InvoiceItemSeed item :
                invoice.items()
        ) {
            Product product =
                    requireCatalogReference(
                            shopCode,
                            productsBySku,
                            item.productSku(),
                            "Product"
                    );

            BigDecimal lineTotal =
                    product.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            item.quantity()
                                    )
                            );

            total =
                    total.add(
                            lineTotal
                    );
        }

        return total;
    }

    private Map<String, Integer>
    calculateAllSoldQuantities(
            DemoShopDataset dataset
    ) {
        Map<String, Integer> soldQuantities =
                new HashMap<>();

        for (
                InvoiceSeed invoice :
                dataset.invoices()
        ) {
            for (
                    InvoiceItemSeed item :
                    invoice.items()
            ) {
                soldQuantities.merge(
                        normalizeKey(
                                item.productSku()
                        ),
                        item.quantity(),
                        Integer::sum
                );
            }
        }

        return soldQuantities;
    }

    private LocalDateTime determineBaseTime(
            DemoShopDataset dataset
    ) {
        return dataset.invoices()
                .stream()
                .map(
                        InvoiceSeed::createdAt
                )
                .min(
                        LocalDateTime::compareTo
                )
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Demo Invoice catalog is empty"
                        )
                )
                .minusDays(
                        30
                );
    }

    private <T> T requireCatalogReference(
            DemoShopCode shopCode,
            Map<String, T> values,
            String key,
            String entityName
    ) {
        T value =
                values.get(
                        normalizeKey(
                                key
                        )
                );

        if (value == null) {
            throw invalidDataset(
                    shopCode,
                    entityName
                            + " catalog reference is missing: "
                            + key
            );
        }

        return value;
    }

    private void requireEntityId(
            DemoShopCode shopCode,
            Long entityId,
            String entityName
    ) {
        if (entityId == null) {
            throw invalidDataset(
                    shopCode,
                    entityName + " ID is missing"
            );
        }
    }

    private void requireShopOwnership(
            DemoShopCode shopCode,
            Shop expectedShop,
            Shop actualShop,
            String entityName
    ) {
        if (actualShop == null
                || actualShop.getId() == null
                || !Objects.equals(
                expectedShop.getId(),
                actualShop.getId()
        )) {
            throw invalidDataset(
                    shopCode,
                    entityName
                            + " belongs to the wrong Shop"
            );
        }
    }

    private void requireExactText(
            DemoShopCode shopCode,
            String expected,
            String actual,
            String fieldName
    ) {
        if (!Objects.equals(
                expected,
                actual
        )) {
            throw invalidDataset(
                    shopCode,
                    fieldName + " is inconsistent"
            );
        }
    }

    private void requireMoney(
            DemoShopCode shopCode,
            BigDecimal expected,
            BigDecimal actual,
            String fieldName
    ) {
        if (expected == null
                || actual == null
                || expected.compareTo(
                actual
        ) != 0) {
            throw invalidDataset(
                    shopCode,
                    fieldName + " is inconsistent"
            );
        }
    }

    private void requireTime(
            DemoShopCode shopCode,
            LocalDateTime expected,
            LocalDateTime actual,
            String fieldName
    ) {
        if (!Objects.equals(
                expected,
                actual
        )) {
            throw invalidDataset(
                    shopCode,
                    fieldName + " is inconsistent"
            );
        }
    }

    private String normalizeKey(
            String value
    ) {
        if (value == null) {
            return "";
        }

        return value
                .trim()
                .toLowerCase(
                        Locale.ROOT
                );
    }

    private IllegalStateException invalidDataset(
            DemoShopCode shopCode,
            String message
    ) {
        return new IllegalStateException(
                "Invalid deterministic demo data for "
                        + shopCode.getCode()
                        + ": "
                        + message
        );
    }

    private record MovementKey(
            String productSku,
            String type,
            Integer quantity,
            String note,
            LocalDateTime movementDate,
            LocalDateTime createdAt
    ) {
    }

    private static final class CreatedCounts {

        private int categories;
        private int suppliers;
        private int products;
        private int inventories;
        private int invoices;
        private int invoiceItems;
        private int stockMovements;

        private void add(
                CreatedCounts other
        ) {
            categories +=
                    other.categories;

            suppliers +=
                    other.suppliers;

            products +=
                    other.products;

            inventories +=
                    other.inventories;

            invoices +=
                    other.invoices;

            invoiceItems +=
                    other.invoiceItems;

            stockMovements +=
                    other.stockMovements;
        }
    }
}