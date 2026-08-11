package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Compact listing representation for paginated search results.
 */
public record GoodsSummaryVO(
        String id,
        String title,
        BigDecimal price,
        String status,
        CategoryVO category,
        String coverImage,
        SellerVO seller,
        long viewCount,
        LocalDateTime createTime
) {
}
