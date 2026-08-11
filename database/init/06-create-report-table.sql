-- Campus Market administration and report schema (stage 6).
USE campus_market;

-- New and edited goods enter moderation before becoming publicly visible.
ALTER TABLE `goods`
    MODIFY COLUMN `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING'
    COMMENT 'PENDING, ON_SALE, REJECTED, RESERVED, SOLD or OFF_SHELF';

CREATE TABLE IF NOT EXISTS `report` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `reporter_id` BIGINT UNSIGNED NOT NULL COMMENT 'Reporting user id',
    `reported_user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT 'Reported user id',
    `goods_id` BIGINT UNSIGNED DEFAULT NULL COMMENT 'Reported goods id',
    `reason` VARCHAR(100) NOT NULL COMMENT 'Report reason',
    `description` VARCHAR(500) NOT NULL COMMENT 'Detailed report description',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, RESOLVED or REJECTED',
    `handler_id` BIGINT UNSIGNED DEFAULT NULL COMMENT 'Administrator user id',
    `handle_result` VARCHAR(500) DEFAULT NULL COMMENT 'Administrator resolution notes',
    `handle_time` DATETIME DEFAULT NULL COMMENT 'Resolution time',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    KEY `idx_report_status_create` (`status`, `create_time`, `id`),
    KEY `idx_report_reporter` (`reporter_id`, `create_time`),
    KEY `idx_report_goods` (`goods_id`),
    KEY `idx_report_reported_user` (`reported_user_id`),
    CONSTRAINT `fk_report_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_report_reported_user` FOREIGN KEY (`reported_user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_report_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_report_handler` FOREIGN KEY (`handler_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `chk_report_target` CHECK (`reported_user_id` IS NOT NULL OR `goods_id` IS NOT NULL),
    CONSTRAINT `chk_report_status` CHECK (`status` IN ('PENDING', 'RESOLVED', 'REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='User moderation report';
