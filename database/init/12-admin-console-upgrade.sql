-- Administration console upgrade: notices and auditable administrator actions.
USE campus_market;

CREATE TABLE IF NOT EXISTS `platform_notice` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `title` VARCHAR(120) NOT NULL COMMENT 'Notice title',
    `content` TEXT NOT NULL COMMENT 'Notice content',
    `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, PUBLISHED or OFFLINE',
    `publisher_id` BIGINT UNSIGNED NOT NULL COMMENT 'Administrator user id',
    `publish_time` DATETIME DEFAULT NULL COMMENT 'First or latest publish time',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_notice_status_publish` (`status`, `publish_time`, `id`),
    KEY `idx_notice_publisher` (`publisher_id`, `create_time`),
    CONSTRAINT `fk_notice_publisher` FOREIGN KEY (`publisher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `chk_notice_status` CHECK (`status` IN ('DRAFT', 'PUBLISHED', 'OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Platform notice';

CREATE TABLE IF NOT EXISTS `admin_operation_log` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `admin_id` BIGINT UNSIGNED NOT NULL COMMENT 'Administrator user id',
    `module` VARCHAR(40) NOT NULL COMMENT 'Operation module',
    `action` VARCHAR(60) NOT NULL COMMENT 'Operation action',
    `target_type` VARCHAR(40) DEFAULT NULL COMMENT 'Target entity type',
    `target_id` VARCHAR(64) DEFAULT NULL COMMENT 'Target entity id',
    `detail` VARCHAR(500) DEFAULT NULL COMMENT 'Human-readable detail',
    `ip_address` VARCHAR(64) DEFAULT NULL COMMENT 'Request source IP',
    `result` VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT 'Operation result',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_admin_log_admin_time` (`admin_id`, `create_time`, `id`),
    KEY `idx_admin_log_module_time` (`module`, `create_time`, `id`),
    CONSTRAINT `fk_admin_log_admin` FOREIGN KEY (`admin_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Administrator operation audit log';
