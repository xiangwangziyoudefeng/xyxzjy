package com.campus.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GoodsImageAssociationService {

    private static final List<String> MUTABLE_STATUSES = List.of("PENDING", "ON_SALE", "REJECTED");

    private final ImageStorageService imageStorageService;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final GoodsDetailCacheService goodsDetailCacheService;
    private final GoodsListCacheService goodsListCacheService;

    @Transactional
    public StoredImage store(MultipartFile file, Long goodsId, Long userId) {
        Goods goods = null;
        int nextSortOrder = 1;
        if (goodsId != null) {
            goods = goodsMapper.selectById(goodsId);
            if (goods == null || !MUTABLE_STATUSES.contains(goods.getStatus())) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在或当前状态不可修改");
            }
            if (!userId.equals(goods.getSellerId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "只能为自己的商品上传图片");
            }
            List<GoodsImage> currentImages = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                    .eq(GoodsImage::getGoodsId, goodsId)
                    .orderByDesc(GoodsImage::getSortOrder)
                    .last("LIMIT 1"));
            nextSortOrder = currentImages.isEmpty() ? 1 : currentImages.get(0).getSortOrder() + 1;
            if (nextSortOrder > 9) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "商品图片数量不能超过9张");
            }
        }

        StoredImage stored = imageStorageService.store(file);
        if (goods != null) {
            GoodsImage image = new GoodsImage();
            image.setGoodsId(goodsId);
            image.setImageUrl(stored.objectName());
            image.setSortOrder(nextSortOrder);
            try {
                goodsImageMapper.insert(image);
            } catch (RuntimeException exception) {
                imageStorageService.deleteManagedObjects(List.of(stored.objectName()));
                throw exception;
            }
            goodsDetailCacheService.evictAfterCommit(goodsId);
            goodsListCacheService.invalidateAfterCommit();
        }
        return stored;
    }
}
