-- DEVELOPMENT ONLY.
-- Repairs the current local development seed data after an incorrectly encoded import.
-- Do not run this script against production data. Production migrations must never delete business rows.

SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE campus_market;

ALTER DATABASE campus_market CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `user` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `category` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `goods` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `goods_image` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `orders` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `message` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
ALTER TABLE `report` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

START TRANSACTION;

-- Remove only the known broken local seed batch. The timestamp, IDs, seller and missing orders
-- together prevent this cleanup from matching ordinary business records.
DELETE g
FROM `goods` g
JOIN `user` u ON u.id = g.seller_id
LEFT JOIN `orders` o ON o.goods_id = g.id
WHERE g.id IN (1, 2, 3, 4, 5)
  AND u.username = 'admin'
  AND u.email = 'admin@qq.com'
  AND g.create_time = '2026-08-03 16:10:27'
  AND o.id IS NULL;

INSERT INTO `category` (`id`, `name`, `sort_order`, `status`) VALUES
    (1, '数码电子', 10, 1),
    (2, '书籍教材', 20, 1),
    (3, '生活用品', 30, 1),
    (4, '服装配饰', 40, 1),
    (5, '运动户外', 50, 1),
    (6, '宿舍好物', 60, 1),
    (7, '乐器文娱', 70, 1),
    (8, '其他闲置', 99, 1)
ON DUPLICATE KEY UPDATE
    `name` = VALUES(`name`),
    `sort_order` = VALUES(`sort_order`),
    `status` = VALUES(`status`);

-- Password values below are BCrypt hashes. Plaintext passwords are intentionally not stored here.
INSERT INTO `user` (`id`, `username`, `password`, `nickname`, `school`, `email`, `role`, `status`, `deleted`) VALUES
    (900000000000000001, 'campus_demo', '$2a$10$Gdi.YxyGx2FkGbxgKE.5kOs2aGCitJINxKRfIUgRjAv6KCS4VOYbG', '校园小助手', '示例大学', 'campus_demo@dev.local', 'USER', 1, 0),
    (900000000000000002, 'campus_friend', '$2a$10$Gdi.YxyGx2FkGbxgKE.5kOs2aGCitJINxKRfIUgRjAv6KCS4VOYbG', '绿色循环社', '示例大学', 'campus_friend@dev.local', 'USER', 1, 0)
ON DUPLICATE KEY UPDATE
    `password` = VALUES(`password`),
    `nickname` = VALUES(`nickname`),
    `school` = VALUES(`school`),
    `email` = VALUES(`email`),
    `role` = VALUES(`role`),
    `status` = VALUES(`status`),
    `deleted` = VALUES(`deleted`);

UPDATE `user`
SET `nickname` = '校园管理员', `school` = '示例大学'
WHERE `username` = 'admin' AND `email` = 'admin@qq.com';

INSERT INTO `goods` (`id`, `seller_id`, `category_id`, `title`, `description`, `price`, `status`, `view_count`, `deleted`) VALUES
    (910000000000000001, (SELECT id FROM `user` WHERE username = 'campus_demo'), 1, '九成新机械键盘', '青轴机械键盘，功能正常，附原装数据线，可在校内当面试用。', 128.00, 'ON_SALE', 36, 0),
    (910000000000000002, (SELECT id FROM `user` WHERE username = 'campus_demo'), 2, 'Java 17 核心技术教材', '课程结束后闲置，书页整洁，重点章节有少量铅笔标注。', 32.00, 'ON_SALE', 21, 0),
    (910000000000000003, (SELECT id FROM `user` WHERE username = 'campus_friend'), 3, '宿舍暖光台灯', '三档亮度可调，Type-C 供电，适合夜间阅读。', 45.00, 'ON_SALE', 18, 0),
    (910000000000000004, (SELECT id FROM `user` WHERE username = 'campus_friend'), 4, '春秋连帽卫衣', 'M 码，穿过两次，已清洗，无污渍和破损。', 69.00, 'ON_SALE', 12, 0),
    (910000000000000005, (SELECT id FROM `user` WHERE username = 'campus_demo'), 5, '入门羽毛球拍一对', '轻量球拍两支，附拍套，适合体育课和日常锻炼。', 58.00, 'ON_SALE', 27, 0),
    (910000000000000006, (SELECT id FROM `user` WHERE username = 'campus_friend'), 6, '可折叠宿舍收纳架', '三层金属收纳架，可折叠，尺寸适合书桌侧边。', 36.00, 'ON_SALE', 9, 0)
ON DUPLICATE KEY UPDATE
    `seller_id` = VALUES(`seller_id`),
    `category_id` = VALUES(`category_id`),
    `title` = VALUES(`title`),
    `description` = VALUES(`description`),
    `price` = VALUES(`price`),
    `status` = VALUES(`status`),
    `view_count` = VALUES(`view_count`),
    `deleted` = VALUES(`deleted`);

INSERT INTO `goods_image` (`id`, `goods_id`, `image_url`, `sort_order`) VALUES
    (920000000000000001, 910000000000000001, '/uploads/default-goods.svg', 0),
    (920000000000000002, 910000000000000002, '/uploads/default-goods.svg', 0),
    (920000000000000003, 910000000000000003, '/uploads/default-goods.svg', 0),
    (920000000000000004, 910000000000000004, '/uploads/default-goods.svg', 0),
    (920000000000000005, 910000000000000005, '/uploads/default-goods.svg', 0),
    (920000000000000006, 910000000000000006, '/uploads/default-goods.svg', 0)
ON DUPLICATE KEY UPDATE
    `goods_id` = VALUES(`goods_id`),
    `image_url` = VALUES(`image_url`),
    `sort_order` = VALUES(`sort_order`);

COMMIT;
