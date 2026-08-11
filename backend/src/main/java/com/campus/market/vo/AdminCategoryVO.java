package com.campus.market.vo;

import java.time.LocalDateTime;

/** Category row for the administrator console. */
public record AdminCategoryVO(
        String id,
        String name,
        int sortOrder,
        boolean enabled,
        long goodsCount,
        LocalDateTime createTime
) {
}
