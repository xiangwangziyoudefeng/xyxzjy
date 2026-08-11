package com.campus.market.vo;

public record AdminUserDetailVO(
        AdminUserVO user,
        long goodsCount,
        long buyingOrderCount,
        long sellingOrderCount
) {
}
