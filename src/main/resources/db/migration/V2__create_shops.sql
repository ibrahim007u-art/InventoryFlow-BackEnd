CREATE TABLE `shops` (
                         `id` BIGINT NOT NULL AUTO_INCREMENT,
                         `name` VARCHAR(150) NOT NULL,
                         `status` VARCHAR(30) NOT NULL,
                         `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                             ON UPDATE CURRENT_TIMESTAMP,

                         PRIMARY KEY (`id`),
                         KEY `idx_shops_status` (`status`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


INSERT INTO `shops` (
    `name`,
    `status`
)
VALUES (
           'Demo Shop',
           'ACTIVE'
       );