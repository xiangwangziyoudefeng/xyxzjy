package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminGoodsDetailVO(
        String id,
        String title,
        String description,
        BigDecimal price,
        String status,
        String categoryId,
        String categoryName,
        String sellerId,
        String sellerName,
        String sellerUsername,
        String coverImage,
        List<String> images,
        long viewCount,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
