package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.PageVO;
import com.campus.market.dto.GoodsCreateRequest;
import com.campus.market.dto.GoodsListQuery;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.entity.Category;
import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.GoodsService;
import com.campus.market.service.GoodsDetailCacheService;
import com.campus.market.service.GoodsListCacheService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.vo.CategoryVO;
import com.campus.market.vo.GoodsDetailVO;
import com.campus.market.vo.GoodsSummaryVO;
import com.campus.market.vo.SellerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implements goods publishing, search, detail views and owner management.
 */
@Service
@RequiredArgsConstructor
public class GoodsServiceImpl implements GoodsService {

    private static final String STATUS_ON_SALE = "ON_SALE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String DEFAULT_COVER = "/uploads/default-goods.svg";
    private static final List<String> OWNER_MUTABLE_STATUSES = List.of("PENDING", "ON_SALE", "REJECTED");

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final GoodsDetailCacheService goodsDetailCacheService;
    private final GoodsListCacheService goodsListCacheService;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    public GoodsDetailVO create(Long sellerId, GoodsCreateRequest request) {
        requireEnabledCategory(request.categoryId());

        Goods goods = new Goods();
        goods.setSellerId(sellerId);
        goods.setCategoryId(request.categoryId());
        goods.setTitle(request.title().trim());
        goods.setDescription(request.description().trim());
        goods.setPrice(request.price());
        goods.setStatus(STATUS_PENDING);
        goods.setViewCount(0L);
        goods.setDeleted(0);
        goodsMapper.insert(goods);
        replaceImages(goods.getId(), request.images());
        return buildDetail(goods);
    }

    @Override
    public PageVO<GoodsSummaryVO> list(GoodsListQuery query) {
        var wrapper = Wrappers.<Goods>lambdaQuery()
                .eq(Goods::getStatus, STATUS_ON_SALE);
        applyListFilters(query, wrapper);
        return goodsListCacheService.get(query, () -> pageSummaries(query, wrapper));
    }

    @Override
    public PageVO<GoodsSummaryVO> my(Long sellerId, GoodsListQuery query) {
        var wrapper = Wrappers.<Goods>lambdaQuery().eq(Goods::getSellerId, sellerId);
        applyListFilters(query, wrapper);
        return pageSummaries(query, wrapper);
    }

    private void applyListFilters(GoodsListQuery query, LambdaQueryWrapper<Goods> wrapper) {
        if (query.getCategoryId() != null) {
            wrapper.eq(Goods::getCategoryId, query.getCategoryId());
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String keyword = query.getKeyword().trim();
            wrapper.and(condition -> condition
                    .like(Goods::getTitle, keyword)
                    .or()
                    .like(Goods::getDescription, keyword));
        }
    }

    private PageVO<GoodsSummaryVO> pageSummaries(
            GoodsListQuery query,
            LambdaQueryWrapper<Goods> wrapper
    ) {
        if ("price_asc".equals(query.getSort())) {
            wrapper.orderByAsc(Goods::getPrice).orderByDesc(Goods::getId);
        } else if ("price_desc".equals(query.getSort())) {
            wrapper.orderByDesc(Goods::getPrice, Goods::getId);
        } else if ("popular".equals(query.getSort())) {
            wrapper.orderByDesc(Goods::getViewCount, Goods::getCreateTime, Goods::getId);
        } else {
            wrapper.orderByDesc(Goods::getCreateTime, Goods::getId);
        }

        IPage<Goods> result = goodsMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        if (result.getRecords().isEmpty()) {
            return PageVO.of(List.of(), result.getTotal(), result.getCurrent(), result.getSize());
        }

        List<Long> goodsIds = result.getRecords().stream().map(Goods::getId).toList();
        Map<Long, String> covers = loadCoverImages(goodsIds);
        Map<Long, Category> categories = loadCategories(result.getRecords());
        Map<Long, User> sellers = loadSellers(result.getRecords());
        List<GoodsSummaryVO> records = result.getRecords().stream()
                .map(goods -> toSummary(goods, categories.get(goods.getCategoryId()), covers.get(goods.getId()),
                        sellers.get(goods.getSellerId())))
                .toList();
        return PageVO.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public GoodsDetailVO detail(Long goodsId) {
        if (goodsMapper.incrementViewCount(goodsId) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        Goods goods = requireGoods(goodsId);
        GoodsDetailVO cached = goodsDetailCacheService.get(goodsId, goods.getUpdateTime());
        return new GoodsDetailVO(cached.id(), cached.title(), cached.description(), cached.price(),
                goods.getStatus(), cached.category(), cached.images(), cached.seller(), goods.getViewCount(),
                cached.createTime(), goods.getUpdateTime());
    }

    @Override
    @Transactional(readOnly = true)
    public GoodsDetailVO manageDetail(Long sellerId, Long goodsId) {
        return buildDetail(requireOwnedGoods(sellerId, goodsId));
    }

    @Override
    @Transactional
    public GoodsDetailVO update(Long sellerId, Long goodsId, GoodsUpdateRequest request) {
        requireOwnedGoods(sellerId, goodsId);
        requireEnabledCategory(request.categoryId());
        int updated = goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .eq(Goods::getId, goodsId)
                .eq(Goods::getSellerId, sellerId)
                .in(Goods::getStatus, OWNER_MUTABLE_STATUSES)
                .set(Goods::getTitle, request.title().trim())
                .set(Goods::getDescription, request.description().trim())
                .set(Goods::getPrice, request.price())
                .set(Goods::getCategoryId, request.categoryId())
                .set(Goods::getStatus, STATUS_PENDING));
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品状态已变化，请刷新后重试");
        }
        replaceImages(goodsId, request.images());
        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
        return buildDetail(requireOwnedGoods(sellerId, goodsId));
    }

    @Override
    @Transactional
    public void delete(Long sellerId, Long goodsId) {
        requireOwnedGoods(sellerId, goodsId);
        List<String> imageReferences = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId))
                .stream().map(GoodsImage::getImageUrl).toList();
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, goodsId));
        int deleted = goodsMapper.delete(Wrappers.<Goods>lambdaQuery()
                .eq(Goods::getId, goodsId)
                .eq(Goods::getSellerId, sellerId)
                .in(Goods::getStatus, OWNER_MUTABLE_STATUSES));
        if (deleted == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品状态已变化，请刷新后重试");
        }
        deleteObjectsAfterCommit(unreferencedByOtherGoods(goodsId, imageReferences));
        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
    }

    private Goods requireOwnedGoods(Long sellerId, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null || !OWNER_MUTABLE_STATUSES.contains(goods.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在或当前状态不可修改");
        }
        if (!sellerId.equals(goods.getSellerId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只能管理自己发布的商品");
        }
        return goods;
    }

    private Goods requireGoods(Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null || !STATUS_ON_SALE.equals(goods.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        return goods;
    }

    private Category requireEnabledCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || !Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品分类不存在或已停用");
        }
        return category;
    }

    private void replaceImages(Long goodsId, List<String> imageUrls) {
        List<String> oldReferences = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId))
                .stream().map(GoodsImage::getImageUrl).toList();
        List<String> normalizedReferences = imageUrls.stream()
                .map(imageStorageService::normalizeReference)
                .toList();
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, goodsId));
        for (int index = 0; index < normalizedReferences.size(); index++) {
            GoodsImage image = new GoodsImage();
            image.setGoodsId(goodsId);
            image.setImageUrl(normalizedReferences.get(index));
            image.setSortOrder(index + 1);
            goodsImageMapper.insert(image);
        }
        Set<String> retained = normalizedReferences.stream()
                .map(this::canonicalStoredReference)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> removedReferences = oldReferences.stream()
                .filter(reference -> !retained.contains(canonicalStoredReference(reference)))
                .toList();
        deleteObjectsAfterCommit(unreferencedByOtherGoods(goodsId, removedReferences));
    }

    private GoodsDetailVO buildDetail(Goods goods) {
        Category category = categoryMapper.selectById(goods.getCategoryId());
        if (category == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品分类不存在");
        }
        User seller = userMapper.selectById(goods.getSellerId());
        if (seller == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品卖家不存在");
        }
        List<String> images = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goods.getId())
                        .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                .stream()
                .map(GoodsImage::getImageUrl)
                .map(imageStorageService::toPublicUrl)
                .toList();
        if (images.isEmpty()) {
            images = List.of(DEFAULT_COVER);
        }
        return new GoodsDetailVO(
                String.valueOf(goods.getId()), goods.getTitle(), goods.getDescription(), goods.getPrice(),
                goods.getStatus(), toCategoryVO(category), images,
                new SellerVO(String.valueOf(seller.getId()), seller.getNickname(), seller.getSchool()),
                goods.getViewCount(), goods.getCreateTime(), goods.getUpdateTime());
    }

    private Map<Long, String> loadCoverImages(List<Long> goodsIds) {
        Map<Long, String> covers = new LinkedHashMap<>();
        goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .in(GoodsImage::getGoodsId, goodsIds)
                        .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                .forEach(image -> covers.putIfAbsent(image.getGoodsId(),
                        imageStorageService.toPublicUrl(image.getImageUrl())));
        return covers;
    }

    private void deleteObjectsAfterCommit(List<String> references) {
        if (references.isEmpty()) return;
        Runnable cleanup = () -> imageStorageService.deleteManagedObjects(references);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cleanup.run();
                }
            });
        } else {
            cleanup.run();
        }
    }

    private String canonicalStoredReference(String reference) {
        try {
            return imageStorageService.normalizeReference(reference);
        } catch (BusinessException exception) {
            return reference == null ? "" : reference.trim();
        }
    }

    private List<String> unreferencedByOtherGoods(Long goodsId, List<String> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        Set<String> referencesUsedByOtherGoods = goodsImageMapper.selectList(
                        Wrappers.<GoodsImage>lambdaQuery().ne(GoodsImage::getGoodsId, goodsId))
                .stream()
                .map(GoodsImage::getImageUrl)
                .map(this::canonicalStoredReference)
                .collect(Collectors.toSet());
        return candidates.stream()
                .filter(reference -> !referencesUsedByOtherGoods.contains(canonicalStoredReference(reference)))
                .toList();
    }

    private Map<Long, Category> loadCategories(List<Goods> goods) {
        List<Long> categoryIds = goods.stream().map(Goods::getCategoryId).distinct().toList();
        return categoryMapper.selectByIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    private Map<Long, User> loadSellers(List<Goods> goods) {
        List<Long> sellerIds = goods.stream().map(Goods::getSellerId).distinct().toList();
        return userMapper.selectByIds(sellerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private GoodsSummaryVO toSummary(Goods goods, Category category, String coverImage, User seller) {
        return new GoodsSummaryVO(
                String.valueOf(goods.getId()), goods.getTitle(), goods.getPrice(), goods.getStatus(), toCategoryVO(category),
                coverImage == null || coverImage.isBlank() ? DEFAULT_COVER : coverImage,
                seller == null ? null : new SellerVO(String.valueOf(seller.getId()), seller.getNickname(), seller.getSchool()),
                goods.getViewCount(), goods.getCreateTime());
    }

    private CategoryVO toCategoryVO(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryVO(String.valueOf(category.getId()), category.getName());
    }
}
