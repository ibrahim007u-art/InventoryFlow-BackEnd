package com.ibrahim.inventory.demo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable deterministic business-data definitions for
 * the approved public-demo Shops.
 *
 * This class contains definitions only. It performs no
 * repository or database operations.
 *
 * Stable identifiers:
 * - Category: exact name inside one demo Shop
 * - Supplier: exact name inside one demo Shop
 * - Product: Shop-scoped SKU
 * - Invoice: Shop-scoped invoice number
 */
public final class DemoBusinessDataCatalog {

    private static final BigDecimal
            MAXIMUM_MONEY_AMOUNT =
            new BigDecimal("99999999.99");

    private static final Map<
            DemoShopCode,
            DemoShopDataset
            > DATASETS =
            Map.of(
                    DemoShopCode.NOVA_RETAIL,
                    novaRetailDataset(),

                    DemoShopCode.METRO_MOBILE,
                    metroMobileDataset(),

                    DemoShopCode.GREENCARE_WELLNESS,
                    greenCareDataset()
            );

    static {
        validateCompleteCatalog();
    }

    private DemoBusinessDataCatalog() {
    }

    /**
     * Returns the deterministic dataset for one approved
     * demo Shop.
     */
    public static DemoShopDataset requireDataset(
            DemoShopCode shopCode
    ) {
        Objects.requireNonNull(
                shopCode,
                "Demo Shop code is required"
        );

        DemoShopDataset dataset =
                DATASETS.get(
                        shopCode
                );

        if (dataset == null) {
            throw new IllegalArgumentException(
                    "No business dataset is configured for "
                            + shopCode
            );
        }

        return dataset;
    }

    /**
     * Returns all immutable demo-Shop datasets.
     */
    public static Map<
            DemoShopCode,
            DemoShopDataset
            > getAllDatasets() {

        return DATASETS;
    }

    private static DemoShopDataset
    novaRetailDataset() {

        return new DemoShopDataset(
                List.of(
                        new CategorySeed(
                                "Groceries",
                                "Everyday packaged food and household grocery essentials."
                        ),

                        new CategorySeed(
                                "Household Care",
                                "Cleaning and home-maintenance products."
                        ),

                        new CategorySeed(
                                "Stationery",
                                "Writing and everyday office supplies."
                        ),

                        new CategorySeed(
                                "Daily Essentials",
                                "Frequently purchased personal and convenience items."
                        )
                ),

                List.of(
                        new SupplierSeed(
                                "Southern Foods Distribution",
                                "orders@southernfoods.demo.invalid",
                                "00000 11001",
                                "Fictional Food Distribution Centre, Chennai"
                        ),

                        new SupplierSeed(
                                "BrightHome Supplies",
                                "sales@brighthome.demo.invalid",
                                "00000 11002",
                                "Fictional Household Supply Hub, Chennai"
                        ),

                        new SupplierSeed(
                                "PaperTrail Wholesale",
                                "business@papertrail.demo.invalid",
                                "00000 11003",
                                "Fictional Stationery Warehouse, Chennai"
                        )
                ),

                List.of(
                        new ProductSeed(
                                "NR-RICE-5KG",
                                "Premium Rice 5 kg",
                                "Everyday premium rice pack suitable for family use.",
                                money("349.00"),
                                8,
                                28,
                                "Groceries",
                                "Southern Foods Distribution"
                        ),

                        new ProductSeed(
                                "NR-OIL-1L",
                                "Sunflower Oil 1 L",
                                "Refined sunflower cooking oil in a sealed one-litre pack.",
                                money("169.00"),
                                6,
                                18,
                                "Groceries",
                                "Southern Foods Distribution"
                        ),

                        new ProductSeed(
                                "NR-BISCUIT-500G",
                                "Family Biscuit Pack 500 g",
                                "Assorted tea-time biscuits packed for family use.",
                                money("85.00"),
                                5,
                                20,
                                "Groceries",
                                "Southern Foods Distribution"
                        ),

                        new ProductSeed(
                                "NR-CLEANER-1L",
                                "Floor Cleaner 1 L",
                                "Concentrated floor-cleaning liquid with a fresh fragrance.",
                                money("145.00"),
                                5,
                                12,
                                "Household Care",
                                "BrightHome Supplies"
                        ),

                        new ProductSeed(
                                "NR-NOTE-A5",
                                "A5 Ruled Notebook",
                                "Compact ruled notebook for school, office and personal notes.",
                                money("65.00"),
                                6,
                                14,
                                "Stationery",
                                "PaperTrail Wholesale"
                        ),

                        new ProductSeed(
                                "NR-BATTERY-AA4",
                                "AA Battery Pack of 4",
                                "Four-pack of general-purpose AA batteries.",
                                money("110.00"),
                                4,
                                9,
                                "Daily Essentials",
                                "BrightHome Supplies"
                        ),

                        new ProductSeed(
                                "NR-SOAP-4PK",
                                "Bath Soap Pack of 4",
                                "Four individually wrapped everyday bathing soaps.",
                                money("160.00"),
                                5,
                                16,
                                "Daily Essentials",
                                "BrightHome Supplies"
                        ),

                        new ProductSeed(
                                "NR-WATER-1L",
                                "Drinking Water 1 L",
                                "Sealed one-litre packaged drinking-water bottle.",
                                money("25.00"),
                                10,
                                30,
                                "Daily Essentials",
                                "Southern Foods Distribution"
                        )
                ),

                List.of(
                        new InvoiceSeed(
                                "DEMO-NOVA-001",
                                "Arun Family",
                                LocalDateTime.of(
                                        2026,
                                        1,
                                        10,
                                        10,
                                        15
                                ),
                                List.of(
                                        item(
                                                "NR-RICE-5KG",
                                                2
                                        ),
                                        item(
                                                "NR-OIL-1L",
                                                2
                                        ),
                                        item(
                                                "NR-SOAP-4PK",
                                                1
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-NOVA-002",
                                "Priya Stores",
                                LocalDateTime.of(
                                        2026,
                                        1,
                                        17,
                                        16,
                                        30
                                ),
                                List.of(
                                        item(
                                                "NR-BATTERY-AA4",
                                                4
                                        ),
                                        item(
                                                "NR-NOTE-A5",
                                                3
                                        ),
                                        item(
                                                "NR-WATER-1L",
                                                2
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-NOVA-003",
                                "Walk-in Customer",
                                LocalDateTime.of(
                                        2026,
                                        1,
                                        24,
                                        12,
                                        10
                                ),
                                List.of(
                                        item(
                                                "NR-CLEANER-1L",
                                                2
                                        ),
                                        item(
                                                "NR-BISCUIT-500G",
                                                3
                                        ),
                                        item(
                                                "NR-WATER-1L",
                                                4
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-NOVA-004",
                                "Meena Household",
                                LocalDateTime.of(
                                        2026,
                                        1,
                                        31,
                                        18,
                                        20
                                ),
                                List.of(
                                        item(
                                                "NR-BATTERY-AA4",
                                                5
                                        ),
                                        item(
                                                "NR-NOTE-A5",
                                                5
                                        ),
                                        item(
                                                "NR-OIL-1L",
                                                2
                                        ),
                                        item(
                                                "NR-SOAP-4PK",
                                                2
                                        ),
                                        item(
                                                "NR-CLEANER-1L",
                                                2
                                        ),
                                        item(
                                                "NR-BISCUIT-500G",
                                                2
                                        ),
                                        item(
                                                "NR-RICE-5KG",
                                                3
                                        )
                                )
                        )
                )
        );
    }

    private static DemoShopDataset
    metroMobileDataset() {

        return new DemoShopDataset(
                List.of(
                        new CategorySeed(
                                "Smartphones",
                                "Demo smartphones across common entry and mid-range segments."
                        ),

                        new CategorySeed(
                                "Chargers and Cables",
                                "Charging adapters and mobile connectivity cables."
                        ),

                        new CategorySeed(
                                "Audio",
                                "Personal mobile-audio accessories."
                        ),

                        new CategorySeed(
                                "Mobile Accessories",
                                "Protective and everyday smartphone accessories."
                        )
                ),

                List.of(
                        new SupplierSeed(
                                "Orion Mobile Distributors",
                                "orders@orionmobile.demo.invalid",
                                "00000 12001",
                                "Fictional Mobile Distribution Centre, Chennai"
                        ),

                        new SupplierSeed(
                                "VoltEdge Accessories",
                                "sales@voltedge.demo.invalid",
                                "00000 12002",
                                "Fictional Accessories Warehouse, Chennai"
                        ),

                        new SupplierSeed(
                                "SoundArc Electronics",
                                "business@soundarc.demo.invalid",
                                "00000 12003",
                                "Fictional Electronics Supply Hub, Chennai"
                        )
                ),

                List.of(
                        new ProductSeed(
                                "MM-A15-128",
                                "A15 Smartphone 128 GB",
                                "Demo 5G smartphone with 128 GB storage.",
                                money("14999.00"),
                                2,
                                8,
                                "Smartphones",
                                "Orion Mobile Distributors"
                        ),

                        new ProductSeed(
                                "MM-X5-128",
                                "X5 Smartphone 128 GB",
                                "Demo smartphone designed for everyday productivity.",
                                money("11999.00"),
                                2,
                                5,
                                "Smartphones",
                                "Orion Mobile Distributors"
                        ),

                        new ProductSeed(
                                "MM-CHARGER-20W",
                                "20 W Fast Charger",
                                "Compact fast-charging wall adapter.",
                                money("899.00"),
                                4,
                                12,
                                "Chargers and Cables",
                                "VoltEdge Accessories"
                        ),

                        new ProductSeed(
                                "MM-CABLE-C-1M",
                                "USB-C Cable 1 m",
                                "One-metre USB-C charging and data cable.",
                                money("399.00"),
                                5,
                                15,
                                "Chargers and Cables",
                                "VoltEdge Accessories"
                        ),

                        new ProductSeed(
                                "MM-EARBUDS-B2",
                                "B2 Wireless Earbuds",
                                "Compact wireless earbuds with charging case.",
                                money("2499.00"),
                                3,
                                10,
                                "Audio",
                                "SoundArc Electronics"
                        ),

                        new ProductSeed(
                                "MM-CASE-A15",
                                "A15 Protective Case",
                                "Shock-resistant protective case for the A15 demo smartphone.",
                                money("499.00"),
                                3,
                                9,
                                "Mobile Accessories",
                                "VoltEdge Accessories"
                        ),

                        new ProductSeed(
                                "MM-POWER-10K",
                                "10000 mAh Power Bank",
                                "Portable power bank with dual-device charging support.",
                                money("1599.00"),
                                2,
                                7,
                                "Mobile Accessories",
                                "SoundArc Electronics"
                        ),

                        new ProductSeed(
                                "MM-GLASS-A15",
                                "A15 Tempered Glass",
                                "Scratch-resistant screen protector for the A15 demo smartphone.",
                                money("299.00"),
                                5,
                                20,
                                "Mobile Accessories",
                                "VoltEdge Accessories"
                        )
                ),

                List.of(
                        new InvoiceSeed(
                                "DEMO-METRO-001",
                                "Kavin",
                                LocalDateTime.of(
                                        2026,
                                        2,
                                        8,
                                        11,
                                        20
                                ),
                                List.of(
                                        item(
                                                "MM-A15-128",
                                                1
                                        ),
                                        item(
                                                "MM-CASE-A15",
                                                2
                                        ),
                                        item(
                                                "MM-GLASS-A15",
                                                2
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-METRO-002",
                                "Nila",
                                LocalDateTime.of(
                                        2026,
                                        2,
                                        15,
                                        15,
                                        40
                                ),
                                List.of(
                                        item(
                                                "MM-CHARGER-20W",
                                                2
                                        ),
                                        item(
                                                "MM-CABLE-C-1M",
                                                2
                                        ),
                                        item(
                                                "MM-EARBUDS-B2",
                                                1
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-METRO-003",
                                "Omar",
                                LocalDateTime.of(
                                        2026,
                                        2,
                                        22,
                                        13,
                                        5
                                ),
                                List.of(
                                        item(
                                                "MM-X5-128",
                                                1
                                        ),
                                        item(
                                                "MM-POWER-10K",
                                                2
                                        ),
                                        item(
                                                "MM-CABLE-C-1M",
                                                2
                                        ),
                                        item(
                                                "MM-GLASS-A15",
                                                3
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-METRO-004",
                                "Walk-in Customer",
                                LocalDateTime.of(
                                        2026,
                                        2,
                                        28,
                                        18,
                                        15
                                ),
                                List.of(
                                        item(
                                                "MM-A15-128",
                                                1
                                        ),
                                        item(
                                                "MM-X5-128",
                                                1
                                        ),
                                        item(
                                                "MM-CHARGER-20W",
                                                3
                                        ),
                                        item(
                                                "MM-CABLE-C-1M",
                                                2
                                        ),
                                        item(
                                                "MM-EARBUDS-B2",
                                                3
                                        ),
                                        item(
                                                "MM-CASE-A15",
                                                7
                                        ),
                                        item(
                                                "MM-POWER-10K",
                                                3
                                        ),
                                        item(
                                                "MM-GLASS-A15",
                                                2
                                        )
                                )
                        )
                )
        );
    }

    private static DemoShopDataset
    greenCareDataset() {

        return new DemoShopDataset(
                List.of(
                        new CategorySeed(
                                "Wellness Supplements",
                                "Everyday nutrition and wellness-support products."
                        ),

                        new CategorySeed(
                                "Personal Care",
                                "Personal hygiene and daily-care products."
                        ),

                        new CategorySeed(
                                "First Aid",
                                "Basic first-aid and protective-care supplies."
                        ),

                        new CategorySeed(
                                "Health Devices",
                                "Simple health-monitoring devices for home use."
                        )
                ),

                List.of(
                        new SupplierSeed(
                                "VitalSpring Labs",
                                "orders@vitalspring.demo.invalid",
                                "00000 13001",
                                "Fictional Wellness Supply Centre, Chennai"
                        ),

                        new SupplierSeed(
                                "PureCare Hygiene",
                                "sales@purecare.demo.invalid",
                                "00000 13002",
                                "Fictional Hygiene Distribution Hub, Chennai"
                        ),

                        new SupplierSeed(
                                "MedAssist Supplies",
                                "business@medassist.demo.invalid",
                                "00000 13003",
                                "Fictional Medical Supply Warehouse, Chennai"
                        )
                ),

                List.of(
                        new ProductSeed(
                                "GC-VITC-60",
                                "Vitamin C Tablets 60",
                                "Demo vitamin C supplement containing sixty tablets.",
                                money("499.00"),
                                5,
                                20,
                                "Wellness Supplements",
                                "VitalSpring Labs"
                        ),

                        new ProductSeed(
                                "GC-PAIN-10",
                                "Pain Relief Tablets 10",
                                "Demo pack of ten general pain-relief tablets.",
                                money("75.00"),
                                5,
                                18,
                                "First Aid",
                                "MedAssist Supplies"
                        ),

                        new ProductSeed(
                                "GC-HANDWASH-500",
                                "Hand Wash 500 ml",
                                "Gentle liquid hand wash for regular household use.",
                                money("180.00"),
                                6,
                                14,
                                "Personal Care",
                                "PureCare Hygiene"
                        ),

                        new ProductSeed(
                                "GC-SANITIZER-200",
                                "Hand Sanitizer 200 ml",
                                "Portable alcohol-based hand sanitiser.",
                                money("120.00"),
                                4,
                                10,
                                "Personal Care",
                                "PureCare Hygiene"
                        ),

                        new ProductSeed(
                                "GC-BANDAGE-10",
                                "Adhesive Bandages Pack of 10",
                                "Ten individually wrapped adhesive bandages.",
                                money("95.00"),
                                7,
                                25,
                                "First Aid",
                                "MedAssist Supplies"
                        ),

                        new ProductSeed(
                                "GC-THERMO-DIG",
                                "Digital Thermometer",
                                "Compact digital thermometer for household temperature checks.",
                                money("350.00"),
                                2,
                                8,
                                "Health Devices",
                                "MedAssist Supplies"
                        ),

                        new ProductSeed(
                                "GC-MASK-20",
                                "Protective Masks Pack of 20",
                                "Pack of twenty disposable protective face masks.",
                                money("160.00"),
                                8,
                                30,
                                "First Aid",
                                "MedAssist Supplies"
                        ),

                        new ProductSeed(
                                "GC-ORAL-100",
                                "Oral Care Rinse 100 ml",
                                "Compact antibacterial oral-care rinse.",
                                money("110.00"),
                                5,
                                16,
                                "Personal Care",
                                "PureCare Hygiene"
                        )
                ),

                List.of(
                        new InvoiceSeed(
                                "DEMO-GREEN-001",
                                "Anitha",
                                LocalDateTime.of(
                                        2026,
                                        3,
                                        7,
                                        10,
                                        35
                                ),
                                List.of(
                                        item(
                                                "GC-VITC-60",
                                                2
                                        ),
                                        item(
                                                "GC-PAIN-10",
                                                2
                                        ),
                                        item(
                                                "GC-HANDWASH-500",
                                                2
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-GREEN-002",
                                "Raman",
                                LocalDateTime.of(
                                        2026,
                                        3,
                                        14,
                                        14,
                                        10
                                ),
                                List.of(
                                        item(
                                                "GC-SANITIZER-200",
                                                4
                                        ),
                                        item(
                                                "GC-BANDAGE-10",
                                                2
                                        ),
                                        item(
                                                "GC-MASK-20",
                                                4
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-GREEN-003",
                                "Farah",
                                LocalDateTime.of(
                                        2026,
                                        3,
                                        21,
                                        17,
                                        25
                                ),
                                List.of(
                                        item(
                                                "GC-THERMO-DIG",
                                                1
                                        ),
                                        item(
                                                "GC-ORAL-100",
                                                2
                                        ),
                                        item(
                                                "GC-MASK-20",
                                                2
                                        ),
                                        item(
                                                "GC-PAIN-10",
                                                2
                                        )
                                )
                        ),

                        new InvoiceSeed(
                                "DEMO-GREEN-004",
                                "Walk-in Customer",
                                LocalDateTime.of(
                                        2026,
                                        3,
                                        28,
                                        12,
                                        45
                                ),
                                List.of(
                                        item(
                                                "GC-VITC-60",
                                                4
                                        ),
                                        item(
                                                "GC-PAIN-10",
                                                3
                                        ),
                                        item(
                                                "GC-HANDWASH-500",
                                                6
                                        ),
                                        item(
                                                "GC-SANITIZER-200",
                                                6
                                        ),
                                        item(
                                                "GC-BANDAGE-10",
                                                3
                                        ),
                                        item(
                                                "GC-THERMO-DIG",
                                                2
                                        ),
                                        item(
                                                "GC-MASK-20",
                                                4
                                        ),
                                        item(
                                                "GC-ORAL-100",
                                                2
                                        )
                                )
                        )
                )
        );
    }

    private static InvoiceItemSeed item(
            String productSku,
            int quantity
    ) {
        return new InvoiceItemSeed(
                productSku,
                quantity
        );
    }

    private static BigDecimal money(
            String value
    ) {
        return new BigDecimal(
                value
        );
    }

    private static void validateCompleteCatalog() {
        for (DemoShopCode shopCode
                : DemoShopCode.values()) {

            DemoShopDataset dataset =
                    DATASETS.get(
                            shopCode
                    );

            if (dataset == null) {
                throw new IllegalStateException(
                        "Missing business dataset for "
                                + shopCode
                );
            }

            validateDataset(
                    shopCode,
                    dataset
            );
        }

        if (DATASETS.size()
                != DemoShopCode.values().length) {

            throw new IllegalStateException(
                    "Unexpected demo-Shop dataset configuration"
            );
        }
    }

    private static void validateDataset(
            DemoShopCode shopCode,
            DemoShopDataset dataset
    ) {
        if (dataset.categories().isEmpty()) {
            throw invalidCatalog(
                    shopCode,
                    "At least one Category is required"
            );
        }

        if (dataset.suppliers().isEmpty()) {
            throw invalidCatalog(
                    shopCode,
                    "At least one Supplier is required"
            );
        }

        if (dataset.products().isEmpty()) {
            throw invalidCatalog(
                    shopCode,
                    "At least one Product is required"
            );
        }

        if (dataset.invoices().isEmpty()) {
            throw invalidCatalog(
                    shopCode,
                    "At least one Invoice is required"
            );
        }

        Set<String> categoryNames =
                new HashSet<>();

        for (CategorySeed category
                : dataset.categories()) {

            requireUnique(
                    shopCode,
                    categoryNames,
                    category.name(),
                    "Category name"
            );
        }

        Set<String> supplierNames =
                new HashSet<>();

        for (SupplierSeed supplier
                : dataset.suppliers()) {

            requireUnique(
                    shopCode,
                    supplierNames,
                    supplier.name(),
                    "Supplier name"
            );
        }

        Map<String, ProductSeed>
                productsBySku =
                new HashMap<>();

        for (ProductSeed product
                : dataset.products()) {

            String normalizedSku =
                    normalizeKey(
                            product.sku()
                    );

            if (productsBySku.put(
                    normalizedSku,
                    product
            ) != null) {
                throw invalidCatalog(
                        shopCode,
                        "Duplicate Product SKU: "
                                + product.sku()
                );
            }

            if (!categoryNames.contains(
                    normalizeKey(
                            product.categoryName()
                    )
            )) {
                throw invalidCatalog(
                        shopCode,
                        "Product references an unknown Category: "
                                + product.sku()
                );
            }

            if (!supplierNames.contains(
                    normalizeKey(
                            product.supplierName()
                    )
            )) {
                throw invalidCatalog(
                        shopCode,
                        "Product references an unknown Supplier: "
                                + product.sku()
                );
            }
        }

        Set<String> invoiceNumbers =
                new HashSet<>();

        Map<String, Integer>
                soldQuantityBySku =
                new HashMap<>();

        LocalDateTime previousInvoiceTime =
                null;

        for (InvoiceSeed invoice
                : dataset.invoices()) {

            requireUnique(
                    shopCode,
                    invoiceNumbers,
                    invoice.invoiceNumber(),
                    "Invoice number"
            );

            if (previousInvoiceTime != null
                    && invoice.createdAt()
                    .isBefore(
                            previousInvoiceTime
                    )) {

                throw invalidCatalog(
                        shopCode,
                        "Invoices must be ordered by creation time"
                );
            }

            previousInvoiceTime =
                    invoice.createdAt();

            Set<String> invoiceProductSkus =
                    new HashSet<>();

            for (InvoiceItemSeed item
                    : invoice.items()) {

                String normalizedSku =
                        normalizeKey(
                                item.productSku()
                        );

                ProductSeed product =
                        productsBySku.get(
                                normalizedSku
                        );

                if (product == null) {
                    throw invalidCatalog(
                            shopCode,
                            "Invoice references an unknown Product SKU: "
                                    + item.productSku()
                    );
                }

                if (!invoiceProductSkus.add(
                        normalizedSku
                )) {
                    throw invalidCatalog(
                            shopCode,
                            "Invoice contains a duplicate Product SKU: "
                                    + invoice.invoiceNumber()
                    );
                }

                soldQuantityBySku.merge(
                        normalizedSku,
                        item.quantity(),
                        Integer::sum
                );
            }
        }

        boolean hasLowStockProduct =
                false;

        boolean hasOutOfStockProduct =
                false;

        for (Map.Entry<
                String,
                ProductSeed
                > entry
                : productsBySku.entrySet()) {

            ProductSeed product =
                    entry.getValue();

            int soldQuantity =
                    soldQuantityBySku.getOrDefault(
                            entry.getKey(),
                            0
                    );

            if (soldQuantity
                    > product.openingQuantity()) {

                throw invalidCatalog(
                        shopCode,
                        "Invoice quantity exceeds opening stock for "
                                + product.sku()
                );
            }

            int finalQuantity =
                    product.openingQuantity()
                            - soldQuantity;

            if (finalQuantity == 0) {
                hasOutOfStockProduct =
                        true;
            }

            if (finalQuantity > 0
                    && finalQuantity
                    <= product.minimumStock()) {

                hasLowStockProduct =
                        true;
            }
        }

        if (!hasLowStockProduct) {
            throw invalidCatalog(
                    shopCode,
                    "Dataset must contain at least one low-stock Product"
            );
        }

        if (!hasOutOfStockProduct) {
            throw invalidCatalog(
                    shopCode,
                    "Dataset must contain at least one out-of-stock Product"
            );
        }
    }

    private static void requireUnique(
            DemoShopCode shopCode,
            Set<String> existingValues,
            String value,
            String fieldName
    ) {
        if (!existingValues.add(
                normalizeKey(
                        value
                )
        )) {
            throw invalidCatalog(
                    shopCode,
                    "Duplicate "
                            + fieldName
                            + ": "
                            + value
            );
        }
    }

    private static String normalizeKey(
            String value
    ) {
        return value
                .trim()
                .toLowerCase(
                        Locale.ROOT
                );
    }

    private static IllegalStateException
    invalidCatalog(
            DemoShopCode shopCode,
            String message
    ) {
        return new IllegalStateException(
                "Invalid demo business dataset for "
                        + shopCode.getCode()
                        + ": "
                        + message
        );
    }

    private static String requireText(
            String value,
            String fieldName
    ) {
        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        return value.trim();
    }

    private static int requireNonNegative(
            Integer value,
            String fieldName
    ) {
        if (value == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        if (value < 0) {
            throw new IllegalArgumentException(
                    fieldName
                            + " must not be negative"
            );
        }

        return value;
    }

    private static int requirePositive(
            Integer value,
            String fieldName
    ) {
        if (value == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        if (value <= 0) {
            throw new IllegalArgumentException(
                    fieldName
                            + " must be greater than zero"
            );
        }

        return value;
    }

    private static BigDecimal requirePrice(
            BigDecimal value
    ) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Product price is required"
            );
        }

        if (value.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Product price must be greater than zero"
            );
        }

        if (value.compareTo(
                MAXIMUM_MONEY_AMOUNT
        ) > 0) {
            throw new IllegalArgumentException(
                    "Product price exceeds the supported limit"
            );
        }

        if (value
                .stripTrailingZeros()
                .scale() > 2) {

            throw new IllegalArgumentException(
                    "Product price must not contain more than two decimal places"
            );
        }

        return value;
    }

    public record DemoShopDataset(
            List<CategorySeed> categories,
            List<SupplierSeed> suppliers,
            List<ProductSeed> products,
            List<InvoiceSeed> invoices
    ) {
        public DemoShopDataset {
            categories =
                    List.copyOf(
                            Objects.requireNonNull(
                                    categories,
                                    "Categories are required"
                            )
                    );

            suppliers =
                    List.copyOf(
                            Objects.requireNonNull(
                                    suppliers,
                                    "Suppliers are required"
                            )
                    );

            products =
                    List.copyOf(
                            Objects.requireNonNull(
                                    products,
                                    "Products are required"
                            )
                    );

            invoices =
                    List.copyOf(
                            Objects.requireNonNull(
                                    invoices,
                                    "Invoices are required"
                            )
                    );
        }
    }

    public record CategorySeed(
            String name,
            String description
    ) {
        public CategorySeed {
            name =
                    requireText(
                            name,
                            "Category name"
                    );

            description =
                    requireText(
                            description,
                            "Category description"
                    );
        }
    }

    public record SupplierSeed(
            String name,
            String email,
            String phone,
            String address
    ) {
        public SupplierSeed {
            name =
                    requireText(
                            name,
                            "Supplier name"
                    );

            email =
                    requireText(
                            email,
                            "Supplier email"
                    );

            phone =
                    requireText(
                            phone,
                            "Supplier phone"
                    );

            address =
                    requireText(
                            address,
                            "Supplier address"
                    );
        }
    }

    public record ProductSeed(
            String sku,
            String name,
            String description,
            BigDecimal price,
            Integer minimumStock,
            Integer openingQuantity,
            String categoryName,
            String supplierName
    ) {
        public ProductSeed {
            sku =
                    requireText(
                            sku,
                            "Product SKU"
                    );

            name =
                    requireText(
                            name,
                            "Product name"
                    );

            description =
                    requireText(
                            description,
                            "Product description"
                    );

            price =
                    requirePrice(
                            price
                    );

            minimumStock =
                    requireNonNegative(
                            minimumStock,
                            "Minimum stock"
                    );

            openingQuantity =
                    requireNonNegative(
                            openingQuantity,
                            "Opening quantity"
                    );

            categoryName =
                    requireText(
                            categoryName,
                            "Product Category name"
                    );

            supplierName =
                    requireText(
                            supplierName,
                            "Product Supplier name"
                    );
        }
    }

    public record InvoiceSeed(
            String invoiceNumber,
            String customerName,
            LocalDateTime createdAt,
            List<InvoiceItemSeed> items
    ) {
        public InvoiceSeed {
            invoiceNumber =
                    requireText(
                            invoiceNumber,
                            "Invoice number"
                    );

            customerName =
                    requireText(
                            customerName,
                            "Customer name"
                    );

            createdAt =
                    Objects.requireNonNull(
                            createdAt,
                            "Invoice creation time is required"
                    );

            items =
                    List.copyOf(
                            Objects.requireNonNull(
                                    items,
                                    "Invoice items are required"
                            )
                    );

            if (items.isEmpty()) {
                throw new IllegalArgumentException(
                        "Invoice must contain at least one item"
                );
            }
        }
    }

    public record InvoiceItemSeed(
            String productSku,
            Integer quantity
    ) {
        public InvoiceItemSeed {
            productSku =
                    requireText(
                            productSku,
                            "Invoice Product SKU"
                    );

            quantity =
                    requirePositive(
                            quantity,
                            "Invoice item quantity"
                    );
        }
    }
}