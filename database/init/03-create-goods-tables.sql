-- Campus Market goods center schema (stage 3).
USE campus_market;

CREATE TABLE IF NOT EXISTS `category` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `name` VARCHAR(50) NOT NULL COMMENT 'Category name',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT 'Display order',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0 disabled, 1 enabled',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`name`),
    KEY `idx_category_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Goods category';

CREATE TABLE IF NOT EXISTS `goods` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `seller_id` BIGINT UNSIGNED NOT NULL COMMENT 'Seller user id',
    `category_id` BIGINT UNSIGNED NOT NULL COMMENT 'Category id',
    `title` VARCHAR(100) NOT NULL COMMENT 'Goods title',
    `description` TEXT NOT NULL COMMENT 'Goods description',
    `price` DECIMAL(10,2) NOT NULL COMMENT 'Sale price',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, ON_SALE, REJECTED, RESERVED, SOLD or OFF_SHELF',
    `view_count` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Detail views',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    KEY `idx_goods_seller` (`seller_id`, `deleted`, `create_time`),
    KEY `idx_goods_category_status` (`category_id`, `status`, `deleted`, `create_time`),
    KEY `idx_goods_status_create` (`status`, `deleted`, `create_time`),
    KEY `idx_goods_title` (`title`),
    CONSTRAINT `fk_goods_seller` FOREIGN KEY (`seller_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_goods_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `chk_goods_price` CHECK (`price` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Second-hand goods';

CREATE TABLE IF NOT EXISTS `goods_image` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `goods_id` BIGINT UNSIGNED NOT NULL COMMENT 'Goods id',
    `image_url` VARCHAR(500) NOT NULL COMMENT 'Image URL',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT 'Image display order',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_goods_image_sort` (`goods_id`, `sort_order`),
    KEY `idx_goods_image_goods` (`goods_id`),
    CONSTRAINT `fk_goods_image_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Goods image';

INSERT INTO `category` (`id`, `name`, `sort_order`, `status`) VALUES
    (1, '数码电子', 10, 1),
    (2, '书籍教材', 20, 1),
    (3, '生活用品', 30, 1),
    (4, '服装配饰', 40, 1),
    (5, '运动户外', 50, 1),
    (6, '其他闲置', 99, 1)
ON DUPLICATE KEY UPDATE
    `name` = VALUES(`name`),
    `sort_order` = VALUES(`sort_order`),
    `status` = VALUES(`status`);
