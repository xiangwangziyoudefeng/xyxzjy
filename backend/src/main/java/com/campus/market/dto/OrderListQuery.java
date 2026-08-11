package com.campus.market.dto;

import com.campus.market.common.OrderRole;
import com.campus.market.common.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Paginated order query scoped to the authenticated participant.
 */
@Data
public class OrderListQuery {
    @Min(value = 1, message = "页码不能小于1")
    private long page = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private long size = 20;
    private OrderRole role = OrderRole.BUYER;
    private OrderStatus status;
}

