package com.campus.market.service.impl;

import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.GoodsDetailCacheService;
import com.campus.market.service.GoodsListCacheService;
import com.campus.market.service.ImageStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoodsImageCleanupSafetyTest {

    @Mock private GoodsMapper goodsMapper;
    @Mock private GoodsImageMapper goodsImageMapper;
    @Mock private CategoryMapper categoryMapper;
    @Mock private UserMapper userMapper;
    @Mock private GoodsDetailCacheService goodsDetailCacheService;
    @Mock private GoodsListCacheService goodsListCacheService;
    @Mock private ImageStorageService imageStorageService;

    private GoodsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new GoodsServiceImpl(goodsMapper, goodsImageMapper, categoryMapper, userMapper,
                goodsDetailCacheService, goodsListCacheService, imageStorageService);
        when(imageStorageService.normalizeReference(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldNotDeleteObjectStillReferencedByAnotherGoods() {
        long ownerId = 11L;
        long goodsId = 21L;
        String sharedObject = "goods/2026/08/shared-object.png";
        Goods goods = goods(goodsId, ownerId);
        GoodsImage current = image(goodsId, sharedObject);
        GoodsImage other = image(22L, sharedObject);

        when(goodsMapper.selectById(goodsId)).thenReturn(goods);
        when(goodsImageMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(current), List.of(other));
        when(goodsMapper.delete(org.mockito.ArgumentMatchers.any())).thenReturn(1);

        service.delete(ownerId, goodsId);

        verify(imageStorageService, never()).deleteManagedObjects(any());
    }

    private Goods goods(Long goodsId, Long ownerId) {
        Goods goods = new Goods();
        goods.setId(goodsId);
        goods.setSellerId(ownerId);
        goods.setStatus("ON_SALE");
        return goods;
    }

    private GoodsImage image(Long goodsId, String reference) {
        GoodsImage image = new GoodsImage();
        image.setGoodsId(goodsId);
        image.setImageUrl(reference);
        return image;
    }
}
