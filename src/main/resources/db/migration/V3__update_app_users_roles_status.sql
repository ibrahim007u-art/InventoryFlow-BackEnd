ALTER TABLE `app_users`
    ADD COLUMN `status` VARCHAR(30) NULL AFTER `role`,
    ADD COLUMN `shop_id` BIGINT NULL AFTER `status`;

UPDATE `app_users`
SET
    `status` = 'ACTIVE',
    `shop_id` = 1
WHERE `role` IN ('ADMIN', 'STAFF');

ALTER TABLE `app_users`
    ADD KEY `idx_app_users_status` (`status`),
    ADD KEY `idx_app_users_shop_id` (`shop_id`),
    ADD CONSTRAINT `fk_app_users_shop`
        FOREIGN KEY (`shop_id`)
        REFERENCES `shops` (`id`);