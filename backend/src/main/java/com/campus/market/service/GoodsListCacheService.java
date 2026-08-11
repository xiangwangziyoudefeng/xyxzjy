package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.GoodsListQuery;
import com.campus.market.vo.GoodsSummaryVO;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** Cache-aside public goods list cache with versioned, cross-instance invalidation. */
@Service
@RequiredArgsConstructor
@Slf4j
public class GoodsListCacheService {

    private static final String KEY_PREFIX = "campus-market:goods:list:";
    private static final String VERSION_KEY = KEY_PREFIX + "version";
    private static final long FAILURE_BACKOFF_MILLIS = 30_000;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AtomicLong unavailableUntil = new AtomicLong();

    @Value("${app.cache.goods-list.enabled:true}")
    private boolean enabled;

    @Value("${app.cache.goods-list.ttl:PT2M}")
    private Duration ttl;

    public PageVO<GoodsSummaryVO> get(GoodsListQuery query, Supplier<PageVO<GoodsSummaryVO>> loader) {
        if (!cacheAvailable()) return loader.get();
        String key;
        try {
            key = KEY_PREFIX + version() + ":" + hash(canonical(query));
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                JavaType type = objectMapper.getTypeFactory()
                        .constructParametricType(PageVO.class, GoodsSummaryVO.class);
                unavailableUntil.set(0);
                return objectMapper.readValue(cached, type);
            }
        } catch (Exception exception) {
            markUnavailable("read", exception);
            return loader.get();
        }

        PageVO<GoodsSummaryVO> result = loader.get();
        try {
            long jitter = ThreadLocalRandom.current().nextLong(0, 31);
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(result), ttl.plusSeconds(jitter));
            unavailableUntil.set(0);
        } catch (Exception exception) {
            markUnavailable("write", exception);
        }
        return result;
    }

    public void invalidateAfterCommit() {
        if (!enabled) return;
        Runnable invalidation = () -> {
            try {
                redisTemplate.opsForValue().increment(VERSION_KEY);
                unavailableUntil.set(0);
            } catch (Exception exception) {
                markUnavailable("invalidate", exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invalidation.run();
                }
            });
        } else {
            invalidation.run();
        }
    }

    private long version() {
        String value = redisTemplate.opsForValue().get(VERSION_KEY);
        if (value != null) return Long.parseLong(value);
        Boolean created = redisTemplate.opsForValue().setIfAbsent(VERSION_KEY, "1");
        if (Boolean.TRUE.equals(created)) return 1L;
        String current = redisTemplate.opsForValue().get(VERSION_KEY);
        return current == null ? 1L : Long.parseLong(current);
    }

    private String canonical(GoodsListQuery query) {
        String keyword = query.getKeyword() == null ? "" : query.getKeyword().trim().toLowerCase(Locale.ROOT);
        return query.getPage() + "|" + query.getSize() + "|"
                + (query.getCategoryId() == null ? "" : query.getCategoryId()) + "|"
                + query.getSort() + "|" + keyword;
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to create goods list cache key", exception);
        }
    }

    private boolean cacheAvailable() {
        return enabled && System.currentTimeMillis() >= unavailableUntil.get();
    }

    private void markUnavailable(String operation, Exception exception) {
        long now = System.currentTimeMillis();
        long previous = unavailableUntil.getAndSet(now + FAILURE_BACKOFF_MILLIS);
        if (previous <= now) {
            log.warn("Goods list cache {} failed; Redis access paused for {} seconds: cause={}",
                    operation, FAILURE_BACKOFF_MILLIS / 1000, exception.getClass().getSimpleName());
        }
    }
}
