package com.campus.market.dto;

import com.campus.market.common.OrderStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Requested target state. The service validates actor and transition legality.
 */
public record OrderStatusUpdateRequest(
        @NotNull(message = "订单状态不能为空") OrderStatus status
) {
}

