package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.GoodsCreateRequest;
import com.campus.market.dto.GoodsListQuery;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.vo.GoodsDetailVO;
import com.campus.market.vo.GoodsSummaryVO;

/**
 * Goods center application service.
 */
public interface GoodsService {
    GoodsDetailVO create(Long sellerId, GoodsCreateRequest request);
    PageVO<GoodsSummaryVO> list(GoodsListQuery query);
    PageVO<GoodsSummaryVO> my(Long sellerId, GoodsListQuery query);
    GoodsDetailVO detail(Long goodsId);
    GoodsDetailVO manageDetail(Long sellerId, Long goodsId);
    GoodsDetailVO update(Long sellerId, Long goodsId, GoodsUpdateRequest request);
    void delete(Long sellerId, Long goodsId);
}
