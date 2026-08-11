package com.campus.market;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.GoodsImage;
import com.campus.market.mapper.GoodsImageMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileUploadIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private GoodsImageMapper goodsImageMapper;

    @Test
    void shouldRequireAuthenticationStoreImageAndExposeRelativeUrl() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "file", "goods.png", MediaType.IMAGE_PNG_VALUE,
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

        mockMvc.perform(multipart("/api/upload/image").file(image).contextPath("/api"))
                .andExpect(status().isUnauthorized());

        String token = registerAndLogin();
        String response = mockMvc.perform(multipart("/api/upload/image")
                        .file(image)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"))
                .andExpect(jsonPath("$.data.objectName").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andReturn().getResponse().getContentAsString();

        String url = objectMapper.readTree(response).path("data").path("url").asText();
        String filename = url.substring("/uploads/".length());
        Path stored = Path.of(System.getProperty("java.io.tmpdir"), "campus-market-test-uploads", filename);
        Path linkedStored = null;
        try {
            mockMvc.perform(get("/api" + url).contextPath("/api"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));

            String goodsResponse = mockMvc.perform(post("/api/goods")
                            .contextPath("/api")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "title", "上传关联测试商品",
                                    "description", "验证上传接口可直接关联goods_image表",
                                    "price", 18.80,
                                    "categoryId", 1,
                                    "images", List.of(url)))))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            String goodsId = objectMapper.readTree(goodsResponse).path("data").path("id").asText();

            MockMultipartFile linkedImage = new MockMultipartFile(
                    "file", "linked.png", MediaType.IMAGE_PNG_VALUE,
                    new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});
            String linkedResponse = mockMvc.perform(multipart("/api/upload/image")
                            .file(linkedImage)
                            .param("goodsId", goodsId)
                            .contextPath("/api")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                    .andReturn().getResponse().getContentAsString();
            String linkedUrl = objectMapper.readTree(linkedResponse).path("data").path("url").asText();
            linkedStored = Path.of(System.getProperty("java.io.tmpdir"), "campus-market-test-uploads",
                    linkedUrl.substring("/uploads/".length()));

            List<GoodsImage> associated = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                    .eq(GoodsImage::getGoodsId, Long.valueOf(goodsId))
                    .orderByAsc(GoodsImage::getSortOrder));
            org.assertj.core.api.Assertions.assertThat(associated).hasSize(2);
            org.assertj.core.api.Assertions.assertThat(associated).extracting(GoodsImage::getSortOrder)
                    .containsExactly(1, 2);
            org.assertj.core.api.Assertions.assertThat(associated.get(1).getImageUrl()).isEqualTo(linkedUrl);
        } finally {
            Files.deleteIfExists(stored);
            if (linkedStored != null) Files.deleteIfExists(linkedStored);
        }
    }

    @Test
    void shouldRejectUnsupportedFileType() throws Exception {
        String token = registerAndLogin("file_reject", "file_reject@example.com");
        MockMultipartFile text = new MockMultipartFile(
                "file", "payload.txt", MediaType.TEXT_PLAIN_VALUE, "not an image".getBytes());

        mockMvc.perform(multipart("/api/upload/image")
                        .file(text)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("仅支持 JPG、PNG 或 WebP 图片"));
    }

    @Test
    void shouldRejectImageLargerThanFiveMegabytes() throws Exception {
        String token = registerAndLogin("file_large", "file_large@example.com");
        byte[] oversized = new byte[5 * 1024 * 1024 + 1];
        oversized[0] = (byte) 0xff;
        oversized[1] = (byte) 0xd8;
        oversized[2] = (byte) 0xff;
        MockMultipartFile image = new MockMultipartFile(
                "file", "large.jpg", MediaType.IMAGE_JPEG_VALUE, oversized);

        mockMvc.perform(multipart("/api/upload/image")
                        .file(image)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("图片大小不能超过5MB"));
    }

    private String registerAndLogin() throws Exception {
        return registerAndLogin("file_owner", "file_owner@example.com");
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
}
