-- Campus Market user module schema (stage 2).
USE campus_market;

CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `username` VARCHAR(32) NOT NULL COMMENT 'Unique login name',
    `password` VARCHAR(100) NOT NULL COMMENT 'BCrypt password hash',
    `nickname` VARCHAR(50) NOT NULL COMMENT 'Display name',
    `school` VARCHAR(100) NOT NULL COMMENT 'School name',
    `email` VARCHAR(100) NOT NULL COMMENT 'Unique email address',
    `avatar_url` VARCHAR(500) DEFAULT NULL COMMENT 'Avatar URL',
    `bio` VARCHAR(255) DEFAULT NULL COMMENT 'Personal biography',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'Security role',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT 'Account status: 0 disabled, 1 enabled',
    `last_login_time` DATETIME DEFAULT NULL COMMENT 'Last successful login time',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`),
    KEY `idx_user_school` (`school`),
    KEY `idx_user_status` (`status`),
    KEY `idx_user_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Platform user';

