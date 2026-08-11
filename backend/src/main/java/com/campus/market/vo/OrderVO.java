package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Order representation shared by list, detail and state change responses.
 */
public record OrderVO(
        String id,
        String orderNo,
        String goodsId,
        String goodsTitle,
        String goodsCover,
        BigDecimal amount,
        String status,
        String currentUserRole,
        OrderUserVO buyer,
        OrderUserVO seller,
        LocalDateTime finishTime,
        LocalDateTime cancelTime,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}

