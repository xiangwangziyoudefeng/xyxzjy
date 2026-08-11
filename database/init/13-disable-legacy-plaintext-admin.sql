-- Security hardening for installations created by the earliest development seed.
-- The active demo administrator uses BCrypt; this only disables the unused legacy account
-- when its password is still not a BCrypt hash. No account or business data is deleted.
USE campus_market;

UPDATE `user`
SET `status` = 0,
    `password` = '$2a$10$zH56s2w1XLNpVDyB71e66.OD71WXPQAxI319ZLkiGahAxdAKEOQf6',
    `update_time` = CURRENT_TIMESTAMP
WHERE `username` = 'admin'
  AND `role` = 'ADMIN'
  AND `last_login_time` IS NULL
  AND `deleted` = 0
  AND `password` NOT REGEXP '^\\$2[aby]\\$';
