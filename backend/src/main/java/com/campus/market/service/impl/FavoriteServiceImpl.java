package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.PageVO;
import com.campus.market.dto.FavoriteListQuery;
import com.campus.market.entity.Favorite;
import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.FavoriteMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.FavoriteService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.vo.FavoriteGoodsVO;
import com.campus.market.vo.FavoriteStatusVO;
import com.campus.market.vo.SellerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private static final String DEFAULT_COVER = "/uploads/default-goods.svg";

    private final FavoriteMapper favoriteMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    public FavoriteStatusVO add(Long userId, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null || !"ON_SALE".equals(goods.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在或当前不可收藏");
        }
        if (exists(userId, goodsId)) {
            return new FavoriteStatusVO(true);
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setGoodsId(goodsId);
        favoriteMapper.insert(favorite);
        return new FavoriteStatusVO(true);
    }

    @Override
    @Transactional
    public FavoriteStatusVO remove(Long userId, Long goodsId) {
        favoriteMapper.delete(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId));
        return new FavoriteStatusVO(false);
    }

    @Override
    public FavoriteStatusVO status(Long userId, Long goodsId) {
        return new FavoriteStatusVO(exists(userId, goodsId));
    }

    @Override
    public PageVO<FavoriteGoodsVO> list(Long userId, FavoriteListQuery query) {
        IPage<Favorite> result = favoriteMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Favorite>lambdaQuery()
                        .eq(Favorite::getUserId, userId)
                        .orderByDesc(Favorite::getCreateTime, Favorite::getId));
        List<FavoriteGoodsVO> records = result.getRecords().stream()
                .map(this::toVO)
                .filter(java.util.Objects::nonNull)
                .toList();
        return PageVO.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private FavoriteGoodsVO toVO(Favorite favorite) {
        Goods goods = goodsMapper.selectById(favorite.getGoodsId());
        if (goods == null) return null;
        User seller = userMapper.selectById(goods.getSellerId());
        if (seller == null) return null;
        GoodsImage cover = goodsImageMapper.selectOne(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, goods.getId())
                .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId)
                .last("LIMIT 1"));
        return new FavoriteGoodsVO(
                String.valueOf(goods.getId()), goods.getTitle(), goods.getPrice(), goods.getStatus(),
                cover == null ? DEFAULT_COVER : imageStorageService.toPublicUrl(cover.getImageUrl()),
                new SellerVO(String.valueOf(seller.getId()), seller.getNickname(), seller.getSchool()),
                favorite.getCreateTime());
    }

    private boolean exists(Long userId, Long goodsId) {
        return favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId)) > 0;
    }
}
