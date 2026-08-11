package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.OrderCreateRequest;
import com.campus.market.dto.OrderListQuery;
import com.campus.market.dto.OrderStatusUpdateRequest;
import com.campus.market.vo.OrderVO;

/**
 * Order application service and lifecycle boundary.
 */
public interface OrderService {
    OrderVO create(Long buyerId, OrderCreateRequest request);
    PageVO<OrderVO> list(Long userId, OrderListQuery query);
    OrderVO detail(Long userId, Long orderId);
    OrderVO updateStatus(Long userId, Long orderId, OrderStatusUpdateRequest request);
}

