package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Goods moderation list item.
 */
public record AdminGoodsVO(
        String id,
        String title,
        BigDecimal price,
        String status,
        String coverImage,
        String sellerId,
        String sellerName,
        LocalDateTime createTime
) {
}
