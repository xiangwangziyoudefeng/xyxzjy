package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.ReviewCreateRequest;
import com.campus.market.dto.ReviewListQuery;
import com.campus.market.vo.ReviewVO;

public interface ReviewService {
    ReviewVO create(Long reviewerId, ReviewCreateRequest request);
    PageVO<ReviewVO> listByGoods(Long goodsId, ReviewListQuery query);
    PageVO<ReviewVO> listByUser(Long userId, ReviewListQuery query);
    PageVO<ReviewVO> listAll(ReviewListQuery query);
    void delete(Long reviewId);
}
