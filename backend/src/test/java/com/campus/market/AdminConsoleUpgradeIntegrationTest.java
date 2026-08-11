package com.campus.market;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.User;
import com.campus.market.entity.Category;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.UserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminConsoleUpgradeIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserMapper userMapper;
    @Autowired CategoryMapper categoryMapper;

    @Test
    void shouldProtectAndServeDashboardDetailsNoticesAdministratorsAndLogs() throws Exception {
        Account admin = register("console_admin", "console-admin@example.com");
        userMapper.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, admin.id()).set(User::getRole, "ADMIN"));
        String adminToken = login(admin.username());
        Account user = register("console_user", "console-user@example.com");
        String userToken = login(user.username());

        mockMvc.perform(get("/api/admin/dashboard").contextPath("/api"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard").contextPath("/api").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/dashboard").contextPath("/api").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.userCount").isNumber())
                .andExpect(jsonPath("$.data.userTrend.length()").value(7))
                .andExpect(jsonPath("$.data.goodsTrend.length()").value(7))
                .andExpect(jsonPath("$.data.categoryDistribution").isArray());

        mockMvc.perform(get("/api/admin/users/{id}", user.id()).contextPath("/api").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.user.username").value(user.username()))
                .andExpect(jsonPath("$.data.goodsCount").value(0));
        mockMvc.perform(get("/api/admin/admins").contextPath("/api").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records[0].role").value("ADMIN"));

        String created = mockMvc.perform(post("/api/admin/notices").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"毕业设计展示公告\",\"content\":\"公告内容来自真实数据库\",\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andReturn().getResponse().getContentAsString();
        String noticeId = objectMapper.readTree(created).path("data").path("id").asText();
        mockMvc.perform(get("/api/admin/notices").contextPath("/api").header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "毕业设计"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));
        mockMvc.perform(put("/api/admin/notices/{id}", noticeId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"毕业设计展示公告\",\"content\":\"公告已下架\",\"status\":\"OFFLINE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("OFFLINE"));
        mockMvc.perform(get("/api/admin/logs").contextPath("/api").header("Authorization", "Bearer " + adminToken)
                        .param("module", "NOTICE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2));
        mockMvc.perform(delete("/api/admin/notices/{id}", noticeId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldSubmitGoodsReportAndExposeOnlyPublishedNotices() throws Exception {
        Account admin = register("community_admin", "community-admin@example.com");
        userMapper.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, admin.id()).set(User::getRole, "ADMIN"));
        String adminToken = login(admin.username());
        Account seller = register("community_seller", "community-seller@example.com");
        Account buyer = register("community_buyer", "community-buyer@example.com");
        String sellerToken = login(seller.username());
        String buyerToken = login(buyer.username());

        Category category = new Category();
        category.setName("演示分类");
        category.setSortOrder(1);
        category.setStatus(1);
        categoryMapper.insert(category);

        String goodsResponse = mockMvc.perform(post("/api/goods").contextPath("/api")
                        .header("Authorization", "Bearer " + sellerToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"举报闭环商品\",\"description\":\"用于验证真实举报创建链路\",\"price\":19.90,\"categoryId\":" + category.getId() + ",\"images\":[\"/uploads/default-goods.svg\"]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(goodsResponse).path("data").path("id").asText();
        String reportBody = "{\"goodsId\":" + goodsId + ",\"reason\":\"信息需要核实\",\"description\":\"商品描述与页面展示信息存在差异\"}";

        mockMvc.perform(post("/api/reports").contextPath("/api").contentType(MediaType.APPLICATION_JSON).content(reportBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/reports").contextPath("/api").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reportBody))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/reports").contextPath("/api").header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reportBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("PENDING"));
        mockMvc.perform(post("/api/reports").contextPath("/api").header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reportBody))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/admin/reports").contextPath("/api").header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "信息需要核实"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(post("/api/admin/notices").contextPath("/api").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"公开公告\",\"content\":\"用户端可以读取\",\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/admin/notices").contextPath("/api").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"内部草稿\",\"content\":\"用户端不可读取\",\"status\":\"DRAFT\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/notices").contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("公开公告"));
    }

    private Account register(String username, String email) throws Exception {
        String response = mockMvc.perform(post("/api/auth/register").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Campus@123\",\"nickname\":\"" + username + "\",\"school\":\"示例大学\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return new Account(json.path("data").path("id").asLong(), username);
    }

    private String login(String username) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private record Account(Long id, String username) {}
}
