package com.campus.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.Category;
import com.campus.market.entity.Goods;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.vo.CategoryVO;
import com.campus.market.vo.GoodsDetailVO;
import com.campus.market.vo.SellerVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cache-aside storage for public goods details. Redis failures degrade to MySQL reads.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GoodsDetailCacheService {

    private static final String KEY_PREFIX = "campus-market:goods:detail:";
    private static final String STATUS_ON_SALE = "ON_SALE";
    private static final String DEFAULT_COVER = "/uploads/default-goods.svg";
    private static final long FAILURE_BACKOFF_MILLIS = 30_000;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ImageStorageService imageStorageService;
    private final AtomicLong unavailableUntil = new AtomicLong();

    @Value("${app.cache.goods-detail.enabled:true}")
    private boolean enabled;

    @Value("${app.cache.goods-detail.ttl:PT10M}")
    private Duration ttl;

    public GoodsDetailVO get(Long goodsId, LocalDateTime expectedUpdateTime) {
        String key = key(goodsId);
        if (cacheAvailable()) {
            try {
                String cached = redisTemplate.opsForValue().get(key);
                if (cached != null) {
                    GoodsDetailVO detail = objectMapper.readValue(cached, GoodsDetailVO.class);
                    if (Objects.equals(detail.updateTime(), expectedUpdateTime)) {
                        unavailableUntil.set(0);
                        return detail;
                    }
                    redisTemplate.delete(key);
                }
            } catch (Exception exception) {
                markUnavailable("read", goodsId, exception);
            }
        }

        GoodsDetailVO detail = loadFromDatabase(goodsId);
        if (cacheAvailable()) {
            try {
                long jitterSeconds = ThreadLocalRandom.current().nextLong(0, 61);
                redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(detail),
                        ttl.plusSeconds(jitterSeconds));
                unavailableUntil.set(0);
            } catch (JsonProcessingException exception) {
                log.error("Goods detail cache serialization failed: goodsId={}", goodsId, exception);
            } catch (Exception exception) {
                markUnavailable("write", goodsId, exception);
            }
        }
        return detail;
    }

    /**
     * Invalidates only after a successful transaction commit to prevent stale data after rollback.
     */
    public void evictAfterCommit(Long goodsId) {
        if (!enabled) return;
        Runnable eviction = () -> {
            try {
                redisTemplate.delete(key(goodsId));
            } catch (Exception exception) {
                markUnavailable("evict", goodsId, exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eviction.run();
                }
            });
        } else {
            eviction.run();
        }
    }

    private GoodsDetailVO loadFromDatabase(Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null || !STATUS_ON_SALE.equals(goods.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        Category category = categoryMapper.selectById(goods.getCategoryId());
        User seller = userMapper.selectById(goods.getSellerId());
        if (category == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品分类不存在");
        }
        if (seller == null || !Integer.valueOf(1).equals(seller.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品卖家不存在或已停用");
        }
        List<String> images = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId)
                        .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                .stream().map(GoodsImage::getImageUrl).map(imageStorageService::toPublicUrl).toList();
        if (images.isEmpty()) {
            images = List.of(DEFAULT_COVER);
        }
        return new GoodsDetailVO(
                String.valueOf(goods.getId()), goods.getTitle(), goods.getDescription(), goods.getPrice(),
                goods.getStatus(), new CategoryVO(String.valueOf(category.getId()), category.getName()), images,
                new SellerVO(String.valueOf(seller.getId()), seller.getNickname(), seller.getSchool()),
                goods.getViewCount(), goods.getCreateTime(), goods.getUpdateTime());
    }

    private String key(Long goodsId) {
        return KEY_PREFIX + goodsId;
    }

    private boolean cacheAvailable() {
        return enabled && System.currentTimeMillis() >= unavailableUntil.get();
    }

    private void markUnavailable(String operation, Long goodsId, Exception exception) {
        long now = System.currentTimeMillis();
        long previous = unavailableUntil.getAndSet(now + FAILURE_BACKOFF_MILLIS);
        if (previous <= now) {
            log.warn("Goods detail cache {} failed; Redis reads paused for {} seconds: goodsId={}, cause={}",
                    operation, FAILURE_BACKOFF_MILLIS / 1000, goodsId, exception.getClass().getSimpleName());
        }
    }
}
