/*
 * InventoryFlow legacy business-data backfill.
 *
 * Existing business records were created before row-level
 * Shop ownership was introduced.
 *
 * The audited legacy owner is:
 * - Shop ID: 1
 * - Shop name: Demo Shop
 * - is_demo: false
 *
 * Public-demo Shops must not receive legacy records.
 */

SET @legacy_shop_id := (
    SELECT `id`
    FROM `shops`
    WHERE `id` = 1
      AND `name` = 'Demo Shop'
      AND `is_demo` = 0
    LIMIT 1
);

/*
 * Direct root ownership.
 */
UPDATE `category`
SET `shop_id` = @legacy_shop_id
WHERE `shop_id` IS NULL;

UPDATE `supplier`
SET `shop_id` = @legacy_shop_id
WHERE `shop_id` IS NULL;

UPDATE `product`
SET `shop_id` = @legacy_shop_id
WHERE `shop_id` IS NULL;

UPDATE `sales_invoice`
SET `shop_id` = @legacy_shop_id
WHERE `shop_id` IS NULL;

/*
 * Inventory and stock movements inherit ownership from
 * their associated Product during the backfill.
 */
UPDATE `inventory` inventory_row
    INNER JOIN `product` product_row
ON product_row.`id` = inventory_row.`product_id`
    SET inventory_row.`shop_id` = product_row.`shop_id`
WHERE inventory_row.`shop_id` IS NULL;

UPDATE `stock_movement` movement_row
    INNER JOIN `product` product_row
ON product_row.`id` = movement_row.`product_id`
    SET movement_row.`shop_id` = product_row.`shop_id`
WHERE movement_row.`shop_id` IS NULL;