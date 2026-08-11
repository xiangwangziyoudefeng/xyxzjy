-- Campus Market instant messaging schema (stage 5).
USE campus_market;

CREATE TABLE IF NOT EXISTS `message` (
    `id` BIGINT UNSIGNED NOT NULL COMMENT 'Primary key',
    `sender_id` BIGINT UNSIGNED NOT NULL COMMENT 'Sender user id',
    `receiver_id` BIGINT UNSIGNED NOT NULL COMMENT 'Receiver user id',
    `content` VARCHAR(1000) NOT NULL COMMENT 'Plain text message content',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update time',
    PRIMARY KEY (`id`),
    KEY `idx_message_sender_receiver_time` (`sender_id`, `receiver_id`, `create_time`, `id`),
    KEY `idx_message_receiver_sender_time` (`receiver_id`, `sender_id`, `create_time`, `id`),
    CONSTRAINT `fk_message_sender` FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_message_receiver` FOREIGN KEY (`receiver_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `chk_message_participants` CHECK (`sender_id` <> `receiver_id`),
    CONSTRAINT `chk_message_content` CHECK (CHAR_LENGTH(TRIM(`content`)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Instant message';

