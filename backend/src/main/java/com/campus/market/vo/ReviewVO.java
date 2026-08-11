package com.campus.market.vo;

import java.time.LocalDateTime;

public record ReviewVO(
        String id,
        String orderId,
        String goodsId,
        SellerVO reviewer,
        SellerVO reviewedUser,
        int rating,
        String content,
        LocalDateTime createTime
) {
}
