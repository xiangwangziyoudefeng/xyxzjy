package com.campus.market;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.Report;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.User;
import com.campus.market.mapper.ReportMapper;
import com.campus.market.mapper.GoodsImageMapper;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies ADMIN authorization and all administration workflows end to end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ReportMapper reportMapper;
    @Autowired
    private GoodsImageMapper goodsImageMapper;

    @Test
    void shouldEnforceAdminRoleAndManageUsersGoodsReportsAndStatistics() throws Exception {
        Account admin = register("platform_admin", "admin@example.com");
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, admin.id()).set(User::getRole, "ADMIN"));
        String adminToken = login(admin.username());

        Account seller = register("admin_seller", "admin-seller@example.com");
        String sellerToken = login(seller.username());
        Account reportedUser = register("reported_user", "reported@example.com");
        String reportedToken = login(reportedUser.username());

        mockMvc.perform(get("/api/admin/statistics").contextPath("/api")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "reported_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/admin/orders").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(get("/api/admin/reviews").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(get("/api/admin/settings").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.platformName").value("Campus Market"))
                .andExpect(jsonPath("$.data.redisRateLimitEnabled").value(false));

        String categoryResponse = mockMvc.perform(post("/api/admin/categories").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"管理端测试分类\",\"sortOrder\":88,\"enabled\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("管理端测试分类"))
                .andReturn().getResponse().getContentAsString();
        String categoryId = objectMapper.readTree(categoryResponse).path("data").path("id").asText();
        mockMvc.perform(put("/api/admin/categories/{id}", categoryId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"管理端测试分类已更新\",\"sortOrder\":89,\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
        mockMvc.perform(delete("/api/admin/categories/{id}", categoryId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/admin/users/{id}/status", reportedUser.id()).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));

        mockMvc.perform(get("/api/user/info").contextPath("/api")
                        .header("Authorization", "Bearer " + reportedToken))
                .andExpect(status().isUnauthorized());

        String goodsResponse = mockMvc.perform(post("/api/goods").contextPath("/api")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"待审核测试商品","description":"管理后台审核测试", "price":88.00,
                                 "categoryId":1,"images":["https://example.com/admin-goods.jpg"]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String goodsId = objectMapper.readTree(goodsResponse).path("data").path("id").asText();

        mockMvc.perform(get("/api/goods/list").contextPath("/api").param("keyword", "待审核测试商品"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(put("/api/admin/goods/{id}/audit", goodsId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ON_SALE"));

        String updatePayload = """
                {"title":"管理员编辑后的商品","description":"管理员已核对并更新商品信息", "price":98.50,
                 "categoryId":2,"images":["https://example.com/admin-cover.jpg","https://example.com/admin-detail.jpg"]}
                """;
        mockMvc.perform(put("/api/admin/goods/{id}", goodsId).contextPath("/api")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(updatePayload))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/goods/{id}", goodsId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("管理员编辑后的商品"))
                .andExpect(jsonPath("$.data.coverImage").value("https://example.com/admin-cover.jpg"));
        mockMvc.perform(get("/api/admin/goods/{id}", goodsId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images[0]").value("https://example.com/admin-cover.jpg"))
                .andExpect(jsonPath("$.data.images[1]").value("https://example.com/admin-detail.jpg"));
        java.util.List<GoodsImage> editedImages = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId)).orderByAsc(GoodsImage::getSortOrder));
        org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of(1, 2),
                editedImages.stream().map(GoodsImage::getSortOrder).toList());

        mockMvc.perform(get("/api/goods/list").contextPath("/api").param("keyword", "管理员编辑后的商品"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].seller.nickname").value("admin_seller"));

        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId)));
        mockMvc.perform(get("/api/goods/list").contextPath("/api").param("keyword", "管理员编辑后的商品"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].coverImage").value("/uploads/default-goods.svg"));

        Report report = new Report();
        report.setReporterId(seller.id());
        report.setReportedUserId(reportedUser.id());
        report.setGoodsId(Long.valueOf(goodsId));
        report.setReason("疑似违规商品");
        report.setDescription("商品描述与实物不符，请管理员核查");
        report.setStatus("PENDING");
        reportMapper.insert(report);

        mockMvc.perform(get("/api/admin/reports").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken).param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].goodsId").value(goodsId));

        mockMvc.perform(put("/api/admin/reports/{id}/handle", report.getId()).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"handleResult\":\"已核查并记录处理结果\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        mockMvc.perform(get("/api/admin/statistics").contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userCount").value(3))
                .andExpect(jsonPath("$.data.goodsCount").value(1))
                .andExpect(jsonPath("$.data.orderCount").value(0))
                .andExpect(jsonPath("$.data.finishedOrderAmount").value(0))
                .andExpect(jsonPath("$.data.pendingReportCount").value(0));

        mockMvc.perform(delete("/api/admin/goods/{id}", goodsId).contextPath("/api")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/goods/{id}", goodsId).contextPath("/api"))
                .andExpect(status().isNotFound());
    }

    private Account register(String username, String email) throws Exception {
        String response = mockMvc.perform(post("/api/user/register").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"Campus@123","nickname":"%s",
                                 "school":"示例大学","email":"%s"}
                                """.formatted(username, username, email)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Account(Long.valueOf(objectMapper.readTree(response).path("data").path("id").asText()), username);
    }

    private String login(String username) throws Exception {
        String response = mockMvc.perform(post("/api/user/login").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("token").asText();
    }

    private record Account(Long id, String username) {
    }
}
