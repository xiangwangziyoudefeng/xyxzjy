package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Order;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

/**
 * MyBatis Plus mapper for trade orders.
 */
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * Calculates settled turnover directly in MySQL so the dashboard never
     * relies on client-side or mock aggregation.
     */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status = 'FINISHED'")
    BigDecimal selectFinishedOrderAmount();
}
