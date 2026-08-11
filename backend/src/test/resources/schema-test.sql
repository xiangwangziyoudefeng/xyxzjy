DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `admin_operation_log`;
DROP TABLE IF EXISTS `platform_notice`;
DROP TABLE IF EXISTS `favorite`;
DROP TABLE IF EXISTS `role_permission`;
DROP TABLE IF EXISTS `user_role`;
DROP TABLE IF EXISTS `permission`;
DROP TABLE IF EXISTS `role`;
DROP TABLE IF EXISTS `message`;
DROP TABLE IF EXISTS `report`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `goods_image`;
DROP TABLE IF EXISTS `goods`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
    `id` BIGINT NOT NULL,
    `username` VARCHAR(32) NOT NULL,
    `password` VARCHAR(100) NOT NULL,
    `nickname` VARCHAR(50) NOT NULL,
    `school` VARCHAR(100) NOT NULL,
    `email` VARCHAR(100) NOT NULL,
    `avatar_url` VARCHAR(500),
    `bio` VARCHAR(255),
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER',
    `status` TINYINT NOT NULL DEFAULT 1,
    `last_login_time` TIMESTAMP NULL,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_user_username` UNIQUE (`username`),
    CONSTRAINT `uk_user_email` UNIQUE (`email`)
);

CREATE TABLE `role` (`id` BIGINT PRIMARY KEY,`code` VARCHAR(50) UNIQUE NOT NULL,`name` VARCHAR(80) NOT NULL,`status` TINYINT DEFAULT 1,`create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE `permission` (`id` BIGINT PRIMARY KEY,`code` VARCHAR(100) UNIQUE NOT NULL,`name` VARCHAR(100) NOT NULL,`create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE `user_role` (`id` BIGINT PRIMARY KEY,`user_id` BIGINT NOT NULL,`role_id` BIGINT NOT NULL,`create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,CONSTRAINT `uk_user_role` UNIQUE(`user_id`,`role_id`),FOREIGN KEY(`user_id`) REFERENCES `user`(`id`),FOREIGN KEY(`role_id`) REFERENCES `role`(`id`));
CREATE TABLE `role_permission` (`id` BIGINT PRIMARY KEY,`role_id` BIGINT NOT NULL,`permission_id` BIGINT NOT NULL,`create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,CONSTRAINT `uk_role_permission` UNIQUE(`role_id`,`permission_id`),FOREIGN KEY(`role_id`) REFERENCES `role`(`id`),FOREIGN KEY(`permission_id`) REFERENCES `permission`(`id`));
INSERT INTO `role`(`id`,`code`,`name`) VALUES (1,'USER','普通用户'),(2,'ADMIN','平台管理员');
INSERT INTO `permission`(`id`,`code`,`name`) VALUES (1,'goods:publish','发布商品'),(2,'order:create','创建订单'),(3,'chat:use','即时聊天'),(10,'admin:access','访问管理后台');
INSERT INTO `role_permission`(`id`,`role_id`,`permission_id`) VALUES (1001,1,1),(1002,1,2),(1003,1,3),(2010,2,10);

CREATE TABLE `category` (
    `id` BIGINT NOT NULL,
    `name` VARCHAR(50) NOT NULL,
    `sort_order` INT NOT NULL DEFAULT 0,
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_category_name` UNIQUE (`name`)
);

CREATE TABLE `goods` (
    `id` BIGINT NOT NULL,
    `seller_id` BIGINT NOT NULL,
    `category_id` BIGINT NOT NULL,
    `title` VARCHAR(100) NOT NULL,
    `description` TEXT NOT NULL,
    `price` DECIMAL(10,2) NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    `view_count` BIGINT NOT NULL DEFAULT 0,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_goods_seller` FOREIGN KEY (`seller_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_goods_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`),
    CONSTRAINT `chk_goods_price` CHECK (`price` > 0)
);

CREATE TABLE `goods_image` (
    `id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `image_url` VARCHAR(500) NOT NULL,
    `sort_order` INT NOT NULL DEFAULT 0,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_goods_image_sort` UNIQUE (`goods_id`, `sort_order`),
    CONSTRAINT `fk_goods_image_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE
);

INSERT INTO `category` (`id`, `name`, `sort_order`, `status`) VALUES
    (1, '数码电子', 10, 1),
    (2, '书籍教材', 20, 1),
    (3, '生活用品', 30, 1),
    (4, '服装配饰', 40, 1),
    (5, '运动户外', 50, 1),
    (6, '其他闲置', 99, 1);

CREATE TABLE `orders` (
    `id` BIGINT NOT NULL,
    `order_no` VARCHAR(32) NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `buyer_id` BIGINT NOT NULL,
    `seller_id` BIGINT NOT NULL,
    `goods_title` VARCHAR(100) NOT NULL,
    `goods_cover` VARCHAR(500) NOT NULL,
    `amount` DECIMAL(10,2) NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'WAIT_CONFIRM',
    `finish_time` TIMESTAMP NULL,
    `cancel_time` TIMESTAMP NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_orders_order_no` UNIQUE (`order_no`),
    CONSTRAINT `fk_orders_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`),
    CONSTRAINT `fk_orders_buyer` FOREIGN KEY (`buyer_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_orders_seller` FOREIGN KEY (`seller_id`) REFERENCES `user` (`id`),
    CONSTRAINT `chk_orders_amount` CHECK (`amount` > 0),
    CONSTRAINT `chk_orders_status` CHECK (`status` IN ('WAIT_CONFIRM', 'TRADING', 'FINISHED', 'CANCEL')),
    CONSTRAINT `chk_orders_participants` CHECK (`buyer_id` <> `seller_id`)
);

CREATE TABLE `message` (
    `id` BIGINT NOT NULL,
    `sender_id` BIGINT NOT NULL,
    `receiver_id` BIGINT NOT NULL,
    `content` VARCHAR(1000) NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_message_sender` FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_message_receiver` FOREIGN KEY (`receiver_id`) REFERENCES `user` (`id`),
    CONSTRAINT `chk_message_participants` CHECK (`sender_id` <> `receiver_id`),
    CONSTRAINT `chk_message_content` CHECK (CHAR_LENGTH(TRIM(`content`)) > 0)
);

CREATE TABLE `report` (
    `id` BIGINT NOT NULL,
    `reporter_id` BIGINT NOT NULL,
    `reported_user_id` BIGINT,
    `goods_id` BIGINT,
    `reason` VARCHAR(100) NOT NULL,
    `description` VARCHAR(500) NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    `handler_id` BIGINT,
    `handle_result` VARCHAR(500),
    `handle_time` TIMESTAMP NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_report_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_report_reported_user` FOREIGN KEY (`reported_user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_report_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`),
    CONSTRAINT `fk_report_handler` FOREIGN KEY (`handler_id`) REFERENCES `user` (`id`),
    CONSTRAINT `chk_report_target` CHECK (`reported_user_id` IS NOT NULL OR `goods_id` IS NOT NULL),
    CONSTRAINT `chk_report_status` CHECK (`status` IN ('PENDING', 'RESOLVED', 'REJECTED'))
);

CREATE TABLE `favorite` (
    `id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_favorite_user_goods` UNIQUE (`user_id`, `goods_id`),
    CONSTRAINT `fk_favorite_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_favorite_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE
);

CREATE TABLE `review` (
    `id` BIGINT NOT NULL,
    `order_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `reviewer_id` BIGINT NOT NULL,
    `reviewed_user_id` BIGINT NOT NULL,
    `rating` TINYINT NOT NULL,
    `content` VARCHAR(500) NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_review_order` UNIQUE (`order_id`),
    CONSTRAINT `fk_review_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `fk_review_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`),
    CONSTRAINT `fk_review_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_review_reviewed_user` FOREIGN KEY (`reviewed_user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `chk_review_rating` CHECK (`rating` BETWEEN 1 AND 5),
    CONSTRAINT `chk_review_users` CHECK (`reviewer_id` <> `reviewed_user_id`)
);

CREATE TABLE `platform_notice` (
    `id` BIGINT NOT NULL PRIMARY KEY,
    `title` VARCHAR(120) NOT NULL,
    `content` TEXT NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    `publisher_id` BIGINT NOT NULL,
    `publish_time` TIMESTAMP NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`publisher_id`) REFERENCES `user` (`id`)
);

CREATE TABLE `admin_operation_log` (
    `id` BIGINT NOT NULL PRIMARY KEY,
    `admin_id` BIGINT NOT NULL,
    `module` VARCHAR(40) NOT NULL,
    `action` VARCHAR(60) NOT NULL,
    `target_type` VARCHAR(40),
    `target_id` VARCHAR(64),
    `detail` VARCHAR(500),
    `ip_address` VARCHAR(64),
    `result` VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`admin_id`) REFERENCES `user` (`id`)
);
