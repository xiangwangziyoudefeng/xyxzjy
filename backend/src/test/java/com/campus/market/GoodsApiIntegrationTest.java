package com.campus.market;

import com.campus.market.entity.Goods;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.entity.Category;
import com.campus.market.entity.GoodsImage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end contract test for the complete stage 3 goods lifecycle.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GoodsApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private GoodsMapper goodsMapper;
    @Autowired
    private GoodsImageMapper goodsImageMapper;
    @Autowired
    private CategoryMapper categoryMapper;

    @Test
    void shouldPublishSearchViewUpdateAuthorizeAndDeleteGoods() throws Exception {
        String ownerToken = registerAndLogin("goods_owner", "owner@example.com");
        String otherToken = registerAndLogin("goods_other", "other@example.com");

        mockMvc.perform(get("/api/categories").contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json;charset=UTF-8"))
                .andExpect(jsonPath("$.data[0].name").value("数码电子"));

        String createBody = """
                {
                  "title":"Java 17 编程教材",
                  "description":"九成新，适合课程学习",
                  "price":39.90,
                  "categoryId":2,
                  "images":["https://example.com/book-front.jpg","https://example.com/book-back.jpg"]
                }
                """;
        mockMvc.perform(post("/api/goods")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isUnauthorized());

        String createResponse = mockMvc.perform(post("/api/goods")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.images.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(createResponse).path("data").path("id").asText();
        org.assertj.core.api.Assertions.assertThat(goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId))
                        .orderByAsc(GoodsImage::getSortOrder)))
                .extracting(GoodsImage::getSortOrder)
                .containsExactly(1, 2);

        mockMvc.perform(get("/api/goods/my")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(goodsId));

        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/goods/{id}/manage", goodsId).contextPath("/api"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/goods/{id}/manage", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/goods/{id}/manage", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"));
        approveGoods(goodsId);

        mockMvc.perform(get("/api/goods/list")
                        .contextPath("/api")
                        .param("page", "1")
                        .param("size", "10")
                        .param("categoryId", "2")
                        .param("keyword", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(goodsId))
                .andExpect(jsonPath("$.data.records[0].coverImage").value("https://example.com/book-front.jpg"));

        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCount").value(1))
                .andExpect(jsonPath("$.data.coverImage").value("https://example.com/book-front.jpg"))
                .andExpect(jsonPath("$.data.images.length()").value(2))
                .andExpect(jsonPath("$.data.seller.nickname").value("goods_owner"));

        Category category = categoryMapper.selectById(2L);
        category.setStatus(0);
        categoryMapper.updateById(category);
        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category.id").value("2"));
        mockMvc.perform(get("/api/goods/{id}/manage", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        category.setStatus(1);
        categoryMapper.updateById(category);

        String updateBody = """
                {
                  "title":"Java 17 编程教材（含笔记）",
                  "description":"九成新，附赠课程笔记",
                  "price":35.00,
                  "categoryId":2,
                  "images":["https://example.com/book-new.jpg"]
                }
                """;
        mockMvc.perform(put("/api/goods/{id}", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(put("/api/goods/{id}", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Java 17 编程教材（含笔记）"))
                .andExpect(jsonPath("$.data.images.length()").value(1));
        org.assertj.core.api.Assertions.assertThat(goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId))))
                .singleElement()
                .satisfies(image -> {
                    org.assertj.core.api.Assertions.assertThat(image.getImageUrl())
                            .isEqualTo("https://example.com/book-new.jpg");
                    org.assertj.core.api.Assertions.assertThat(image.getSortOrder()).isEqualTo(1);
                });

        mockMvc.perform(delete("/api/goods/{id}", goodsId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        org.assertj.core.api.Assertions.assertThat(goodsImageMapper.selectCount(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId)))).isZero();

        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnStableDefaultCoverWhenGoodsHasNoImage() throws Exception {
        String ownerToken = registerAndLogin("goods_no_image", "no_image@example.com");
        String createResponse = mockMvc.perform(post("/api/goods")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"无图兜底商品","description":"测试默认商品图","price":9.90,
                                 "categoryId":6,"images":["https://example.com/to-be-removed.jpg"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(createResponse).path("data").path("id").asText();
        approveGoods(goodsId);
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId)));

        mockMvc.perform(get("/api/goods/list").contextPath("/api").param("keyword", "无图兜底商品"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].coverImage").value("/uploads/default-goods.svg"));
        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coverImage").value("/uploads/default-goods.svg"))
                .andExpect(jsonPath("$.data.images[0]").value("/uploads/default-goods.svg"));
    }

    private String registerAndLogin(String username, String email) throws Exception {
        String registerBody = """
                {"username":"%s","password":"Campus@123","nickname":"%s","school":"示例大学","email":"%s"}
                """.formatted(username, username, email);
        mockMvc.perform(post("/api/user/register")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        String loginBody = """
                {"username":"%s","password":"Campus@123"}
                """.formatted(username);
        String response = mockMvc.perform(post("/api/user/login")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("token").asText();
    }

    private void approveGoods(String goodsId) {
        Goods goods = goodsMapper.selectById(Long.valueOf(goodsId));
        goods.setStatus("ON_SALE");
        goodsMapper.updateById(goods);
    }
}
