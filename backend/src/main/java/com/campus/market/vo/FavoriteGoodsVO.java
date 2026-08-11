package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FavoriteGoodsVO(
        String goodsId,
        String title,
        BigDecimal price,
        String status,
        String coverImage,
        SellerVO seller,
        LocalDateTime favoritedAt
) {
}
