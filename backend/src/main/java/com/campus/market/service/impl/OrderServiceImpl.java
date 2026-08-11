package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.OrderRole;
import com.campus.market.common.OrderStatus;
import com.campus.market.common.PageVO;
import com.campus.market.dto.OrderCreateRequest;
import com.campus.market.dto.OrderListQuery;
import com.campus.market.dto.OrderStatusUpdateRequest;
import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.Order;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.OrderService;
import com.campus.market.service.GoodsDetailCacheService;
import com.campus.market.service.GoodsListCacheService;
import com.campus.market.vo.OrderUserVO;
import com.campus.market.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Transaction-safe order lifecycle implementation.
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter ORDER_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final GoodsDetailCacheService goodsDetailCacheService;
    private final GoodsListCacheService goodsListCacheService;

    @Override
    @Transactional
    public OrderVO create(Long buyerId, OrderCreateRequest request) {
        if (goodsMapper.reserveForOrder(request.goodsId()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品已被购买或当前不可交易");
        }

        Goods goods = goodsMapper.selectById(request.goodsId());
        if (goods == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        if (buyerId.equals(goods.getSellerId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能购买自己发布的商品");
        }
        GoodsImage cover = goodsImageMapper.selectOne(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, goods.getId())
                .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId)
                .last("LIMIT 1"));
        if (cover == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品缺少有效图片，暂时无法下单");
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setGoodsId(goods.getId());
        order.setBuyerId(buyerId);
        order.setSellerId(goods.getSellerId());
        order.setGoodsTitle(goods.getTitle());
        order.setGoodsCover(cover.getImageUrl());
        order.setAmount(goods.getPrice());
        order.setStatus(OrderStatus.WAIT_CONFIRM.name());
        orderMapper.insert(order);
        goodsDetailCacheService.evictAfterCommit(goods.getId());
        goodsListCacheService.invalidateAfterCommit();
        return buildVO(order, buyerId, loadUsers(List.of(buyerId, goods.getSellerId())));
    }

    @Override
    public PageVO<OrderVO> list(Long userId, OrderListQuery query) {
        var wrapper = Wrappers.<Order>lambdaQuery();
        if (query.getRole() == OrderRole.SELLER) {
            wrapper.eq(Order::getSellerId, userId);
        } else {
            wrapper.eq(Order::getBuyerId, userId);
        }
        if (query.getStatus() != null) {
            wrapper.eq(Order::getStatus, query.getStatus().name());
        }
        wrapper.orderByDesc(Order::getCreateTime, Order::getId);

        IPage<Order> result = orderMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        if (result.getRecords().isEmpty()) {
            return PageVO.of(List.of(), result.getTotal(), result.getCurrent(), result.getSize());
        }
        List<Long> participantIds = result.getRecords().stream()
                .flatMap(order -> List.of(order.getBuyerId(), order.getSellerId()).stream())
                .distinct()
                .toList();
        Map<Long, User> users = loadUsers(participantIds);
        List<OrderVO> records = result.getRecords().stream()
                .map(order -> buildVO(order, userId, users))
                .toList();
        return PageVO.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public OrderVO detail(Long userId, Long orderId) {
        Order order = requireParticipant(userId, orderId);
        return buildVO(order, userId, loadUsers(List.of(order.getBuyerId(), order.getSellerId())));
    }

    @Override
    @Transactional
    public OrderVO updateStatus(Long userId, Long orderId, OrderStatusUpdateRequest request) {
        Order order = requireParticipant(userId, orderId);
        OrderStatus current = OrderStatus.valueOf(order.getStatus());
        OrderStatus target = request.status();
        validateTransition(userId, order, current, target);

        LocalDateTime now = LocalDateTime.now();
        var update = Wrappers.<Order>lambdaUpdate()
                .eq(Order::getId, orderId)
                .eq(Order::getStatus, current.name())
                .set(Order::getStatus, target.name())
                .set(Order::getUpdateTime, now);
        if (target == OrderStatus.FINISHED) {
            update.set(Order::getFinishTime, now);
        } else if (target == OrderStatus.CANCEL) {
            update.set(Order::getCancelTime, now);
        }
        if (orderMapper.update(null, update) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "订单状态已变化，请刷新后重试");
        }

        if (target == OrderStatus.CANCEL && goodsMapper.releaseFromOrder(order.getGoodsId()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品状态异常，取消失败");
        }
        if (target == OrderStatus.FINISHED && goodsMapper.markAsSold(order.getGoodsId()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品状态异常，完成交易失败");
        }
        if (target == OrderStatus.CANCEL || target == OrderStatus.FINISHED) {
            goodsDetailCacheService.evictAfterCommit(order.getGoodsId());
            goodsListCacheService.invalidateAfterCommit();
        }

        Order updated = orderMapper.selectById(orderId);
        return buildVO(updated, userId, loadUsers(List.of(updated.getBuyerId(), updated.getSellerId())));
    }

    private void validateTransition(
            Long userId,
            Order order,
            OrderStatus current,
            OrderStatus target
    ) {
        if (current == OrderStatus.WAIT_CONFIRM && target == OrderStatus.TRADING) {
            requireSeller(userId, order);
            return;
        }
        if (current == OrderStatus.WAIT_CONFIRM && target == OrderStatus.CANCEL) {
            return;
        }
        if (current == OrderStatus.TRADING && target == OrderStatus.FINISHED) {
            requireBuyer(userId, order);
            return;
        }
        if (current == OrderStatus.TRADING && target == OrderStatus.CANCEL) {
            return;
        }
        throw new BusinessException(HttpStatus.CONFLICT,
                "订单不能从 " + current.name() + " 变更为 " + target.name());
    }

    private Order requireParticipant(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        if (!userId.equals(order.getBuyerId()) && !userId.equals(order.getSellerId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权访问该订单");
        }
        return order;
    }

    private void requireSeller(Long userId, Order order) {
        if (!userId.equals(order.getSellerId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有卖家可以确认订单");
        }
    }

    private void requireBuyer(Long userId, Order order) {
        if (!userId.equals(order.getBuyerId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有买家可以确认交易完成");
        }
    }

    private Map<Long, User> loadUsers(List<Long> userIds) {
        Map<Long, User> users = new HashMap<>();
        userMapper.selectByIds(userIds.stream().distinct().toList())
                .forEach(user -> users.put(user.getId(), user));
        return users;
    }

    private OrderVO buildVO(Order order, Long currentUserId, Map<Long, User> users) {
        User buyer = users.get(order.getBuyerId());
        User seller = users.get(order.getSellerId());
        if (buyer == null || seller == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单参与者不存在");
        }
        return new OrderVO(
                String.valueOf(order.getId()), order.getOrderNo(), String.valueOf(order.getGoodsId()),
                order.getGoodsTitle(), order.getGoodsCover(), order.getAmount(), order.getStatus(),
                currentUserId.equals(order.getBuyerId()) ? OrderRole.BUYER.name() : OrderRole.SELLER.name(),
                toOrderUser(buyer), toOrderUser(seller), order.getFinishTime(), order.getCancelTime(),
                order.getCreateTime(), order.getUpdateTime());
    }

    private OrderUserVO toOrderUser(User user) {
        return new OrderUserVO(String.valueOf(user.getId()), user.getNickname(), user.getSchool());
    }

    private String generateOrderNo() {
        String time = LocalDateTime.now().format(ORDER_TIME_FORMAT);
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return "CM" + time + random;
    }
}
