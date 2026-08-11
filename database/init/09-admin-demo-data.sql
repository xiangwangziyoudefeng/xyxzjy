-- Development seed only. Do not execute automatically in production.
-- Creates a deterministic administrator for local admin-frontend testing.
USE campus_market;

INSERT INTO `user` (
    `id`, `username`, `password`, `nickname`, `school`, `email`, `role`, `status`, `deleted`
) VALUES (
    900000000000000003,
    'campus_admin',
    '$2a$10$Gdi.YxyGx2FkGbxgKE.5kOs2aGCitJINxKRfIUgRjAv6KCS4VOYbG',
    '平台管理员',
    '示例大学',
    'campus_admin@dev.local',
    'ADMIN',
    1,
    0
)
ON DUPLICATE KEY UPDATE
    `password` = VALUES(`password`),
    `nickname` = VALUES(`nickname`),
    `school` = VALUES(`school`),
    `email` = VALUES(`email`),
    `role` = 'ADMIN',
    `status` = 1,
    `deleted` = 0;
