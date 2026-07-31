/*
 * InventoryFlow public-demo metadata.
 *
 * This migration adds authoritative server-side markers for:
 * - permanent fictional demo Shops
 * - permanent demo user accounts
 *
 * Existing Shops and users remain normal records because
 * the new columns default to FALSE.
 */

ALTER TABLE `shops`
    ADD COLUMN `is_demo` TINYINT(1) NOT NULL DEFAULT 0
        AFTER `status`,

    ADD COLUMN `demo_code` VARCHAR(50) NULL
        AFTER `is_demo`,

    ADD CONSTRAINT `uk_shops_demo_code`
        UNIQUE (`demo_code`),

    ADD CONSTRAINT `chk_shops_demo_metadata`
        CHECK (
            (
                `is_demo` = 0
                AND `demo_code` IS NULL
            )
            OR
            (
                `is_demo` = 1
                AND `demo_code` IS NOT NULL
            )
        ),

    ADD KEY `idx_shops_is_demo`
        (`is_demo`);

ALTER TABLE `app_users`
    ADD COLUMN `is_demo` TINYINT(1) NOT NULL DEFAULT 0
        AFTER `shop_id`,

    ADD CONSTRAINT `chk_app_users_is_demo`
        CHECK (`is_demo` IN (0, 1)),

    ADD KEY `idx_app_users_is_demo`
        (`is_demo`);
