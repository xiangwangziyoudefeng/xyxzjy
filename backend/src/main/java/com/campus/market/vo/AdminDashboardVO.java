package com.campus.market.vo;

import java.util.List;

public record AdminDashboardVO(
        AdminStatisticsVO summary,
        List<TrendPoint> userTrend,
        List<TrendPoint> goodsTrend,
        List<MetricPoint> categoryDistribution,
        List<MetricPoint> goodsStatusDistribution,
        List<AdminUserVO> latestUsers,
        List<AdminGoodsVO> latestGoods,
        List<AdminReportVO> pendingReports,
        List<AdminOrderVO> recentOrders
) {
    public record TrendPoint(String date, long value) {}
    public record MetricPoint(String name, long value) {}
}
