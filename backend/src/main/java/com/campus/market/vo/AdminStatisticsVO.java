package com.campus.market.vo;

import java.math.BigDecimal;

/**
 * Core platform totals for the administration dashboard.
 */
public record AdminStatisticsVO(
        long userCount,
        long goodsCount,
        long onSaleGoodsCount,
        long soldGoodsCount,
        long pendingGoodsCount,
        long orderCount,
        long finishedOrderCount,
        BigDecimal finishedOrderAmount,
        long pendingReportCount,
        long todayUserCount,
        long todayGoodsCount
) {
}
