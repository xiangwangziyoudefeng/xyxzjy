package com.campus.market;

import com.campus.market.entity.Category;
import com.campus.market.entity.Goods;
import com.campus.market.entity.User;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.GoodsDetailCacheService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.vo.CategoryVO;
import com.campus.market.vo.GoodsDetailVO;
import com.campus.market.vo.SellerVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies cache-aside reads and explicit eviction without requiring a Redis server.
 */
@ExtendWith(MockitoExtension.class)
class GoodsDetailCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private GoodsMapper goodsMapper;
    @Mock
    private GoodsImageMapper goodsImageMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ImageStorageService imageStorageService;

    private ObjectMapper objectMapper;
    private GoodsDetailCacheService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        service = new GoodsDetailCacheService(redisTemplate, objectMapper, goodsMapper, goodsImageMapper,
                categoryMapper, userMapper, imageStorageService);
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "ttl", Duration.ofMinutes(10));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void shouldLoadDatabaseOnMissThenUseRedisAndEvict() throws Exception {
        long goodsId = 100L;
        LocalDateTime now = LocalDateTime.now();
        Goods goods = new Goods();
        goods.setId(goodsId);
        goods.setSellerId(10L);
        goods.setCategoryId(1L);
        goods.setTitle("缓存商品");
        goods.setDescription("缓存测试");
        goods.setPrice(new BigDecimal("10.00"));
        goods.setStatus("ON_SALE");
        goods.setViewCount(3L);
        goods.setCreateTime(now);
        goods.setUpdateTime(now);
        Category category = new Category();
        category.setId(1L);
        category.setName("数码电子");
        category.setStatus(1);
        User seller = new User();
        seller.setId(10L);
        seller.setNickname("卖家");
        seller.setSchool("示例大学");
        seller.setStatus(1);
        GoodsDetailVO cached = new GoodsDetailVO("100", "缓存商品", "缓存测试",
                new BigDecimal("10.00"), "ON_SALE", new CategoryVO("1", "数码电子"), List.of(),
                new SellerVO("10", "卖家", "示例大学"), 3L, now, now);

        when(valueOperations.get("campus-market:goods:detail:100"))
                .thenReturn(null, objectMapper.writeValueAsString(cached));
        when(goodsMapper.selectById(goodsId)).thenReturn(goods);
        when(categoryMapper.selectById(1L)).thenReturn(category);
        when(userMapper.selectById(10L)).thenReturn(seller);
        when(goodsImageMapper.selectList(any())).thenReturn(List.of());

        assertThat(service.get(goodsId, now).title()).isEqualTo("缓存商品");
        assertThat(service.get(goodsId, now).seller().nickname()).isEqualTo("卖家");
        verify(goodsMapper).selectById(goodsId);
        verify(valueOperations).set(eq("campus-market:goods:detail:100"), anyString(), any(Duration.class));

        service.evictAfterCommit(goodsId);
        verify(redisTemplate).delete("campus-market:goods:detail:100");
    }
}
