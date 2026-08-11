-- Campus Market order module schema (stage 4).
USE campus_market;

ALTER TABLE `goods`
    MODIFY COLUMN `status` VARCHAR(20) NOT NULL DEFAULT 'ON_SALE'
    COMMENT 'ON_SALE, RESERVED, SOLD or OFF_SHELF';

CREATE TABLE IF NOT EXISTS `orders` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `order_no` VARCHAR(32) NOT NULL COMMENT 'Public unique order number',
    `goods_id` BIGINT UNSIGNED NOT NULL COMMENT 'Purchased goods id',
    `buyer_id` BIGINT UNSIGNED NOT NULL COMMENT 'Buyer user id',
    `seller_id` BIGINT UNSIGNED NOT NULL COMMENT 'Seller user id',
    `goods_title` VARCHAR(100) NOT NULL COMMENT 'Goods title snapshot',
    `goods_cover` VARCHAR(500) NOT NULL COMMENT 'Goods cover snapshot',
    `amount` DECIMAL(10,2) NOT NULL COMMENT 'Order amount snapshot',
    `status` VARCHAR(20) NOT NULL DEFAULT 'WAIT_CONFIRM' COMMENT 'WAIT_CONFIRM, TRADING, FINISHED or CANCEL',
    `finish_time` DATETIME DEFAULT NULL COMMENT 'Transaction finish time',
    `cancel_time` DATETIME DEFAULT NULL COMMENT 'Cancellation time',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_orders_order_no` (`order_no`),
    KEY `idx_orders_buyer_status` (`buyer_id`, `status`, `create_time`),
    KEY `idx_orders_seller_status` (`seller_id`, `status`, `create_time`),
    KEY `idx_orders_goods` (`goods_id`, `create_time`),
    CONSTRAINT `fk_orders_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_orders_buyer` FOREIGN KEY (`buyer_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_orders_seller` FOREIGN KEY (`seller_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `chk_orders_amount` CHECK (`amount` > 0),
    CONSTRAINT `chk_orders_status` CHECK (`status` IN ('WAIT_CONFIRM', 'TRADING', 'FINISHED', 'CANCEL')),
    CONSTRAINT `chk_orders_participants` CHECK (`buyer_id` <> `seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Trade order';

