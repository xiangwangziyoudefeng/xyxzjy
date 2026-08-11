-- Production integrity constraints for Campus Market.
USE campus_market;

ALTER TABLE `user`
    ADD CONSTRAINT `chk_user_role` CHECK (`role` IN ('USER', 'ADMIN')),
    ADD CONSTRAINT `chk_user_status` CHECK (`status` IN (0, 1)),
    ADD CONSTRAINT `chk_user_deleted` CHECK (`deleted` IN (0, 1));

ALTER TABLE `category`
    ADD CONSTRAINT `chk_category_status` CHECK (`status` IN (0, 1));

ALTER TABLE `goods`
    ADD CONSTRAINT `chk_goods_status` CHECK (`status` IN
        ('PENDING', 'ON_SALE', 'REJECTED', 'RESERVED', 'SOLD', 'OFF_SHELF')),
    ADD CONSTRAINT `chk_goods_view_count` CHECK (`view_count` >= 0),
    ADD CONSTRAINT `chk_goods_deleted` CHECK (`deleted` IN (0, 1));

