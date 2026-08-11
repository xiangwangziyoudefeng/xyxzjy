package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.OrderCreateRequest;
import com.campus.market.dto.OrderListQuery;
import com.campus.market.dto.OrderStatusUpdateRequest;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.OrderService;
import com.campus.market.vo.OrderVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * REST API for buying goods and managing the order lifecycle.
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping({"", "/create"})
    public ResponseEntity<ApiResponse<OrderVO>> create(@Valid @RequestBody OrderCreateRequest request) {
        OrderVO order = orderService.create(SecurityUtils.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("订单创建成功", order));
    }

    @GetMapping
    public ApiResponse<PageVO<OrderVO>> list(@Valid OrderListQuery query) {
        return ApiResponse.success(orderService.list(SecurityUtils.currentUserId(), query));
    }

    @GetMapping("/my")
    public ApiResponse<PageVO<OrderVO>> myOrders(@Valid OrderListQuery query) {
        query.setRole(com.campus.market.common.OrderRole.BUYER);
        return ApiResponse.success(orderService.list(SecurityUtils.currentUserId(), query));
    }

    @GetMapping("/seller")
    public ApiResponse<PageVO<OrderVO>> sellerOrders(@Valid OrderListQuery query) {
        query.setRole(com.campus.market.common.OrderRole.SELLER);
        return ApiResponse.success(orderService.list(SecurityUtils.currentUserId(), query));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderVO> detail(@PathVariable @Positive(message = "订单ID无效") Long id) {
        return ApiResponse.success(orderService.detail(SecurityUtils.currentUserId(), id));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<OrderVO> updateStatus(
            @PathVariable @Positive(message = "订单ID无效") Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request
    ) {
        return ApiResponse.success("订单状态更新成功",
                orderService.updateStatus(SecurityUtils.currentUserId(), id, request));
    }

    @PutMapping("/{id}/confirm")
    public ApiResponse<OrderVO> confirm(@PathVariable @Positive(message = "订单ID无效") Long id) {
        return updateStatus(id, new OrderStatusUpdateRequest(com.campus.market.common.OrderStatus.TRADING));
    }

    @PutMapping("/{id}/complete")
    public ApiResponse<OrderVO> complete(@PathVariable @Positive(message = "订单ID无效") Long id) {
        return updateStatus(id, new OrderStatusUpdateRequest(com.campus.market.common.OrderStatus.FINISHED));
    }

    @PutMapping("/{id}/cancel")
    public ApiResponse<OrderVO> cancel(@PathVariable @Positive(message = "订单ID无效") Long id) {
        return updateStatus(id, new OrderStatusUpdateRequest(com.campus.market.common.OrderStatus.CANCEL));
    }
}
