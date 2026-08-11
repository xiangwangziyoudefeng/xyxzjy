package com.campus.market.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Order snapshot for the administrator console. */
public record AdminOrderVO(
        String id,
        String orderNo,
        String goodsId,
        String goodsTitle,
        String goodsCover,
        BigDecimal amount,
        String status,
        String buyerId,
        String buyerName,
        String sellerId,
        String sellerName,
        LocalDateTime createTime,
        LocalDateTime finishTime,
        LocalDateTime cancelTime
) {
}
