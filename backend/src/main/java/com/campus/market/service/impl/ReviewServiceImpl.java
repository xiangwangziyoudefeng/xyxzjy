package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.OrderStatus;
import com.campus.market.common.PageVO;
import com.campus.market.dto.ReviewCreateRequest;
import com.campus.market.dto.ReviewListQuery;
import com.campus.market.entity.Order;
import com.campus.market.entity.Review;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ReviewMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.ReviewService;
import com.campus.market.vo.ReviewVO;
import com.campus.market.vo.SellerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public ReviewVO create(Long reviewerId, ReviewCreateRequest request) {
        Order order = orderMapper.selectById(request.orderId());
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        if (!reviewerId.equals(order.getBuyerId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有买家可以评价本次交易");
        }
        if (!OrderStatus.FINISHED.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "交易完成后才能评价");
        }
        if (reviewMapper.selectCount(Wrappers.<Review>lambdaQuery()
                .eq(Review::getOrderId, order.getId())) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "该订单已经评价过了");
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setGoodsId(order.getGoodsId());
        review.setReviewerId(reviewerId);
        review.setReviewedUserId(order.getSellerId());
        review.setRating(request.rating());
        review.setContent(request.content().trim());
        reviewMapper.insert(review);
        return toVO(review, loadUsers(List.of(review.getReviewerId(), review.getReviewedUserId())));
    }

    @Override
    public PageVO<ReviewVO> listByGoods(Long goodsId, ReviewListQuery query) {
        return list(Wrappers.<Review>lambdaQuery().eq(Review::getGoodsId, goodsId), query);
    }

    @Override
    public PageVO<ReviewVO> listByUser(Long userId, ReviewListQuery query) {
        return list(Wrappers.<Review>lambdaQuery().eq(Review::getReviewedUserId, userId), query);
    }

    @Override
    public PageVO<ReviewVO> listAll(ReviewListQuery query) {
        return list(Wrappers.<Review>lambdaQuery(), query);
    }

    @Override
    @Transactional
    public void delete(Long reviewId) {
        if (reviewMapper.deleteById(reviewId) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "评价不存在");
        }
    }

    private PageVO<ReviewVO> list(
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Review> wrapper,
            ReviewListQuery query
    ) {
        wrapper.orderByDesc(Review::getCreateTime, Review::getId);
        IPage<Review> result = reviewMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Long> userIds = result.getRecords().stream()
                .flatMap(review -> List.of(review.getReviewerId(), review.getReviewedUserId()).stream())
                .distinct().toList();
        Map<Long, User> users = loadUsers(userIds);
        List<ReviewVO> records = result.getRecords().stream().map(review -> toVO(review, users)).toList();
        return PageVO.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private ReviewVO toVO(Review review, Map<Long, User> users) {
        User reviewer = users.get(review.getReviewerId());
        User reviewed = users.get(review.getReviewedUserId());
        if (reviewer == null || reviewed == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "评价用户不存在");
        }
        return new ReviewVO(
                String.valueOf(review.getId()), String.valueOf(review.getOrderId()),
                String.valueOf(review.getGoodsId()), toSeller(reviewer), toSeller(reviewed),
                review.getRating(), review.getContent(), review.getCreateTime());
    }

    private Map<Long, User> loadUsers(List<Long> userIds) {
        Map<Long, User> users = new HashMap<>();
        if (!userIds.isEmpty()) {
            userMapper.selectByIds(userIds).forEach(user -> users.put(user.getId(), user));
        }
        return users;
    }

    private SellerVO toSeller(User user) {
        return new SellerVO(String.valueOf(user.getId()), user.getNickname(), user.getSchool());
    }
}
