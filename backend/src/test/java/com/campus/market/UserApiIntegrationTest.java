package com.campus.market;

import com.campus.market.entity.User;
import com.campus.market.mapper.UserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end contract test for registration, login and Bearer authentication.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldRegisterLoginAuthenticateAndUpdateProfile() throws Exception {
        mockMvc.perform(get("/api/user/info").contextPath("/api"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(get("/api/user/info")
                        .contextPath("/api")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        String registerBody = """
                {
                  "username": "student_01",
                  "password": "Campus@123",
                  "nickname": "测试学生",
                  "school": "示例大学",
                  "email": "Student01@Example.com"
                }
                """;
        mockMvc.perform(post("/api/user/register")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.username").value("student_01"))
                .andExpect(jsonPath("$.data.email").value("student01@example.com"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        User storedUser = userMapper.selectById(
                userMapper.selectList(null).get(0).getId());
        assertThat(storedUser.getPassword()).isNotEqualTo("Campus@123");
        assertThat(passwordEncoder.matches("Campus@123", storedUser.getPassword())).isTrue();

        String loginBody = """
                {"username":"student_01","password":"Campus@123"}
                """;
        String loginResponse = mockMvc.perform(post("/api/user/login")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();

        JsonNode loginJson = objectMapper.readTree(loginResponse);
        String token = loginJson.path("data").path("token").asText();

        mockMvc.perform(get("/api/user/info")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("student_01"));

        String updateBody = """
                {
                  "nickname":"新昵称",
                  "school":"示例大学",
                  "email":"student01@example.com",
                  "avatarUrl":"https://example.com/avatar.png",
                  "bio":"热爱循环利用"
                }
                """;
        mockMvc.perform(put("/api/user/info")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("新昵称"))
                .andExpect(jsonPath("$.data.bio").value("热爱循环利用"));
    }

    @Test
    void shouldSupportPreferredAuthEndpoints() throws Exception {
        String registerBody = """
                {
                  "username": "auth_student",
                  "password": "Campus@123",
                  "nickname": "认证测试学生",
                  "school": "示例大学",
                  "email": "auth_student@example.com"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.username").value("auth_student"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"auth_student\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        JsonNode loginData = objectMapper.readTree(loginResponse).path("data");
        String token = loginData.path("token").asText();
        String refreshToken = loginData.path("refreshToken").asText();
        mockMvc.perform(get("/api/user/info")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("auth_student"));

        mockMvc.perform(post("/api/auth/refresh")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    void shouldUploadAvatarForCurrentUserAndKeepItDuringProfileUpdate() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"avatar_student","password":"Campus@123","nickname":"头像学生",
                                 "school":"示例大学","email":"avatar_student@example.com"}
                                """))
                .andExpect(status().isCreated());

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"avatar_student\",\"password\":\"Campus@123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(loginResponse).path("data").path("token").asText();
        Long userId = userMapper.selectOne(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<User>lambdaQuery()
                        .eq(User::getUsername, "avatar_student")).getId();

        MockMultipartFile avatar = new MockMultipartFile("file", "avatar.png", MediaType.IMAGE_PNG_VALUE,
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0});
        mockMvc.perform(multipart("/api/user/avatar").file(avatar)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.avatarUrl")
                        .value(org.hamcrest.Matchers.startsWith("/uploads/avatars/" + userId + "/")));

        mockMvc.perform(put("/api/user/info")
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"头像学生","school":"新校园","email":"avatar_student@example.com",
                                 "bio":"头像已更新"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.school").value("新校园"))
                .andExpect(jsonPath("$.data.avatarUrl")
                        .value(org.hamcrest.Matchers.startsWith("/uploads/avatars/" + userId + "/")));

        MockMultipartFile invalid = new MockMultipartFile("file", "avatar.gif", MediaType.IMAGE_GIF_VALUE,
                new byte[]{'G', 'I', 'F'});
        mockMvc.perform(multipart("/api/user/avatar").file(invalid)
                        .contextPath("/api")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
