package com.campus.market;

import com.campus.market.entity.Goods;
import com.campus.market.mapper.GoodsMapper;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TradeClosureIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private GoodsMapper goodsMapper;

    @Test
    void shouldCompleteOrderFavoriteAndReviewLifecycle() throws Exception {
        String sellerToken = registerAndLogin("closure_seller", "closure_seller@example.com", "交易卖家");
        String buyerToken = registerAndLogin("closure_buyer", "closure_buyer@example.com", "交易买家");
        String goodsId = createApprovedGoods(sellerToken, "交易闭环测试商品");

        mockMvc.perform(post("/api/favorites/{goodsId}", goodsId)
                        .contextPath("/api").header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(true));
        mockMvc.perform(get("/api/favorites/my").contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].goodsId").value(goodsId));

        String orderResponse = mockMvc.perform(post("/api/orders/create").contextPath("/api")
                        .header("Authorization", bearer(buyerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + goodsId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("WAIT_CONFIRM"))
                .andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(orderResponse).path("data").path("id").asText();

        mockMvc.perform(get("/api/orders/my").contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].currentUserRole").value("BUYER"));
        mockMvc.perform(get("/api/orders/seller").contextPath("/api")
                        .header("Authorization", bearer(sellerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].currentUserRole").value("SELLER"));

        mockMvc.perform(put("/api/orders/{id}/confirm", orderId).contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/orders/{id}/confirm", orderId).contextPath("/api")
                        .header("Authorization", bearer(sellerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("TRADING"));
        mockMvc.perform(put("/api/orders/{id}/complete", orderId).contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FINISHED"));

        String reviewBody = """
                {"orderId":"%s","rating":5,"content":"交易顺利，商品描述真实"}
                """.formatted(orderId);
        mockMvc.perform(post("/api/reviews").contextPath("/api")
                        .header("Authorization", bearer(buyerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(reviewBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5))
                .andExpect(jsonPath("$.data.reviewer.nickname").value("交易买家"));
        mockMvc.perform(post("/api/reviews").contextPath("/api")
                        .header("Authorization", bearer(buyerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(reviewBody))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/reviews/goods/{goodsId}", goodsId).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].content").value("交易顺利，商品描述真实"));

        mockMvc.perform(delete("/api/favorites/{goodsId}", goodsId).contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(false));
    }

    @Test
    void shouldCancelOrderAndReleaseGoods() throws Exception {
        String sellerToken = registerAndLogin("cancel_seller", "cancel_seller@example.com", "取消卖家");
        String buyerToken = registerAndLogin("cancel_buyer", "cancel_buyer@example.com", "取消买家");
        String goodsId = createApprovedGoods(sellerToken, "取消订单测试商品");
        String response = mockMvc.perform(post("/api/orders/create").contextPath("/api")
                        .header("Authorization", bearer(buyerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + goodsId + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(response).path("data").path("id").asText();
        mockMvc.perform(put("/api/orders/{id}/cancel", orderId).contextPath("/api")
                        .header("Authorization", bearer(buyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCEL"));
        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ON_SALE"));
    }

    private String createApprovedGoods(String sellerToken, String title) throws Exception {
        String body = """
                {"title":"%s","description":"真实数据库集成测试商品","price":25.80,
                 "categoryId":"1","images":["/uploads/integration-test.png"]}
                """.formatted(title);
        String response = mockMvc.perform(post("/api/goods").contextPath("/api")
                        .header("Authorization", bearer(sellerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(response).path("data").path("id").asText();
        Goods goods = goodsMapper.selectById(Long.valueOf(goodsId));
        goods.setStatus("ON_SALE");
        goodsMapper.updateById(goods);
        return goodsId;
    }

    private String registerAndLogin(String username, String email, String nickname) throws Exception {
        String registerBody = """
                {"username":"%s","password":"Campus@123","nickname":"%s","school":"示例大学","email":"%s"}
                """.formatted(username, nickname, email);
        mockMvc.perform(post("/api/auth/register").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isCreated());
        String response = mockMvc.perform(post("/api/auth/login").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
