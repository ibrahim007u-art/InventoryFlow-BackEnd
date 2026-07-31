/*
 * InventoryFlow row-level tenant ownership.
 *
 * V11 was applied as an empty migration and must remain
 * unchanged to preserve Flyway checksum integrity.
 *
 * This migration safely adds nullable Shop ownership
 * columns to the six root business tables.
 *
 * Existing records are intentionally not backfilled here.
 * The next migration will perform the audited backfill.
 */

ALTER TABLE `category`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;

ALTER TABLE `supplier`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;

ALTER TABLE `product`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;

ALTER TABLE `inventory`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;

ALTER TABLE `stock_movement`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;

ALTER TABLE `sales_invoice`
    ADD COLUMN `shop_id` BIGINT NULL
        AFTER `id`;