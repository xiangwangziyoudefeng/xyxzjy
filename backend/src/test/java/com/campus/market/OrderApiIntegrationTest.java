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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end order lifecycle and goods reservation integration test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private GoodsMapper goodsMapper;

    @Test
    void shouldReserveGoodsEnforceRolesFinishAndReleaseOnCancel() throws Exception {
        String sellerToken = registerAndLogin("order_seller", "order-seller@example.com");
        String buyerToken = registerAndLogin("order_buyer", "order-buyer@example.com");
        String otherBuyerToken = registerAndLogin("order_other", "order-other@example.com");

        String firstGoodsId = publishGoods(sellerToken, "订单测试相机", "https://example.com/camera.jpg");

        mockMvc.perform(post("/api/orders")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + firstGoodsId + "\"}"))
                .andExpect(status().isUnauthorized());

        String orderResponse = mockMvc.perform(post("/api/orders")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + firstGoodsId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("WAIT_CONFIRM"))
                .andExpect(jsonPath("$.data.goodsTitle").value("订单测试相机"))
                .andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(orderResponse).path("data").path("id").asText();

        mockMvc.perform(post("/api/orders")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + otherBuyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + firstGoodsId + "\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/orders/{id}", orderId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + otherBuyerToken))
                .andExpect(status().isForbidden());

        updateStatus(orderId, buyerToken, "TRADING", 403);
        updateStatus(orderId, sellerToken, "TRADING", 200);
        updateStatus(orderId, sellerToken, "FINISHED", 403);
        updateStatus(orderId, buyerToken, "FINISHED", 200);

        mockMvc.perform(get("/api/orders")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + buyerToken)
                        .param("role", "BUYER")
                        .param("status", "FINISHED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(orderId));

        updateStatus(orderId, buyerToken, "CANCEL", 409);

        String secondGoodsId = publishGoods(sellerToken, "可取消订单教材", "https://example.com/textbook.jpg");
        String cancelledOrder = createOrder(secondGoodsId, buyerToken);
        updateStatus(cancelledOrder, buyerToken, "CANCEL", 200);

        String replacementOrder = createOrder(secondGoodsId, otherBuyerToken);
        mockMvc.perform(get("/api/orders/{id}", replacementOrder)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + otherBuyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("WAIT_CONFIRM"));
    }

    private void updateStatus(String orderId, String token, String target, int expectedStatus) throws Exception {
        mockMvc.perform(put("/api/orders/{id}/status", orderId)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + target + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    private String createOrder(String goodsId, String token) throws Exception {
        String response = mockMvc.perform(post("/api/orders")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":\"" + goodsId + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asText();
    }

    private String publishGoods(String sellerToken, String title, String image) throws Exception {
        String body = """
                {"title":"%s","description":"订单模块接口测试商品","price":128.00,"categoryId":1,"images":["%s"]}
                """.formatted(title, image);
        String response = mockMvc.perform(post("/api/goods")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(response).path("data").path("id").asText();
        Goods goods = goodsMapper.selectById(Long.valueOf(goodsId));
        goods.setStatus("ON_SALE");
        goodsMapper.updateById(goods);
        return goodsId;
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
        String response = mockMvc.perform(post("/api/user/login")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }
}
