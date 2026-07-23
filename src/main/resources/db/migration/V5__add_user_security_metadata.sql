ALTER TABLE `app_users`
    ADD COLUMN `token_version` INT NOT NULL DEFAULT 0
    AFTER `shop_id`,

    ADD COLUMN `failed_login_attempts` INT NOT NULL DEFAULT 0
        AFTER `token_version`,

    ADD COLUMN `locked_until` DATETIME NULL
        AFTER `failed_login_attempts`,

    ADD COLUMN `password_changed_at` DATETIME NULL
        AFTER `locked_until`,

    ADD COLUMN `last_login_at` DATETIME NULL
        AFTER `password_changed_at`;

ALTER TABLE `app_users`
    ADD KEY `idx_app_users_locked_until` (`locked_until`);