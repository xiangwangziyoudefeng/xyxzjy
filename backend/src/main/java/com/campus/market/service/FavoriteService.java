package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.FavoriteListQuery;
import com.campus.market.vo.FavoriteGoodsVO;
import com.campus.market.vo.FavoriteStatusVO;

public interface FavoriteService {
    FavoriteStatusVO add(Long userId, Long goodsId);
    FavoriteStatusVO remove(Long userId, Long goodsId);
    FavoriteStatusVO status(Long userId, Long goodsId);
    PageVO<FavoriteGoodsVO> list(Long userId, FavoriteListQuery query);
}
