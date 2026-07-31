/*
 * InventoryFlow database-level tenant ownership enforcement.
 *
 * Prerequisites already verified:
 * - every tenant-owned business row has a valid shop_id
 * - all legacy rows belong to audited legacy Shop ID 1
 * - no public-demo Shop received legacy records
 * - inventory/product ownership matches
 * - stock-movement/product ownership matches
 *
 * This migration:
 * 1. converts shop_id columns to NOT NULL
 * 2. adds Shop indexes and foreign keys
 * 3. replaces global business uniqueness with
 *    tenant-aware composite uniqueness
 */

/* =========================================================
 * CATEGORY
 * ========================================================= */

ALTER TABLE `category`
DROP INDEX `name`,

    MODIFY COLUMN `shop_id` BIGINT NOT NULL
        AFTER `id`,

    ADD KEY `idx_category_shop_id`
        (`shop_id`),

    ADD CONSTRAINT `fk_category_shop`
        FOREIGN KEY (`shop_id`)
        REFERENCES `shops` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

                                                  ADD CONSTRAINT `uk_category_shop_name`
                                                  UNIQUE (`shop_id`, `name`);


/* =========================================================
 * SUPPLIER
 * ========================================================= */

ALTER TABLE `supplier`
    MODIFY COLUMN `shop_id` BIGINT NOT NULL
    AFTER `id`,

    ADD KEY `idx_supplier_shop_id`
    (`shop_id`),

    ADD CONSTRAINT `fk_supplier_shop`
    FOREIGN KEY (`shop_id`)
    REFERENCES `shops` (`id`)
    ON DELETE RESTRICT
        ON UPDATE RESTRICT;


/* =========================================================
 * PRODUCT
 * ========================================================= */

ALTER TABLE `product`
DROP INDEX `sku`,

    MODIFY COLUMN `shop_id` BIGINT NOT NULL
        AFTER `id`,

    ADD KEY `idx_product_shop_id`
        (`shop_id`),

    ADD CONSTRAINT `fk_product_shop`
        FOREIGN KEY (`shop_id`)
        REFERENCES `shops` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

                                                 ADD CONSTRAINT `uk_product_shop_sku`
                                                 UNIQUE (`shop_id`, `sku`);


/* =========================================================
 * INVENTORY
 * ========================================================= */

ALTER TABLE `inventory`
    MODIFY COLUMN `shop_id` BIGINT NOT NULL
    AFTER `id`,

    ADD KEY `idx_inventory_shop_id`
    (`shop_id`),

    ADD CONSTRAINT `fk_inventory_shop`
    FOREIGN KEY (`shop_id`)
    REFERENCES `shops` (`id`)
    ON DELETE RESTRICT
        ON UPDATE RESTRICT;


/* =========================================================
 * STOCK MOVEMENT
 * ========================================================= */

ALTER TABLE `stock_movement`
    MODIFY COLUMN `shop_id` BIGINT NOT NULL
    AFTER `id`,

    ADD KEY `idx_stock_movement_shop_id`
    (`shop_id`),

    ADD CONSTRAINT `fk_stock_movement_shop`
    FOREIGN KEY (`shop_id`)
    REFERENCES `shops` (`id`)
    ON DELETE RESTRICT
        ON UPDATE RESTRICT;


/* =========================================================
 * SALES INVOICE
 * ========================================================= */

ALTER TABLE `sales_invoice`
DROP INDEX `invoice_number`,

    MODIFY COLUMN `shop_id` BIGINT NOT NULL
        AFTER `id`,

    ADD KEY `idx_sales_invoice_shop_id`
        (`shop_id`),

    ADD CONSTRAINT `fk_sales_invoice_shop`
        FOREIGN KEY (`shop_id`)
        REFERENCES `shops` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

                                                            ADD CONSTRAINT `uk_sales_invoice_shop_number`
                                                            UNIQUE (`shop_id`, `invoice_number`);