package com.electrofurniture.retail.auth;

import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static boolean dbCleaned = false;
    private static String storeId;
    private static String accessToken;
    private static String refreshToken;

    @BeforeEach
    void cleanDbOnce() {
        if (!dbCleaned) {
            jdbcTemplate.execute("TRUNCATE TABLE stores CASCADE;");
            dbCleaned = true;
        }
    }

    @Test
    @Order(1)
    void shouldInitializeStoreSuccessfully() throws Exception {
        SetupRequest req = new SetupRequest();
        req.setStoreName("Test Store");
        req.setAdminUsername("admin");
        req.setAdminPassword("admin123!");
        req.setAdminFullName("Admin User");

        String response = mockMvc.perform(post("/api/v1/setup/initialize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.storeId").exists())
            .andExpect(jsonPath("$.adminUserId").exists())
            .andReturn()
            .getResponse()
            .getContentAsString();

        storeId = objectMapper.readTree(response).get("storeId").asText();
    }

    @Test
    @Order(2)
    void shouldLoginSuccessfully() throws Exception {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setUsername("admin");
        req.setPassword("admin123!");
        req.setStoreId(storeId);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.refreshToken").exists())
            .andExpect(jsonPath("$.user.username").value("admin"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        var tree = objectMapper.readTree(response);
        accessToken = tree.get("accessToken").asText();
        refreshToken = tree.get("refreshToken").asText();
    }

    @Test
    @Order(3)
    void shouldRejectWrongPassword() throws Exception {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setUsername("admin");
        req.setPassword("wrongpassword");
        req.setStoreId(storeId);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(4)
    void shouldRejectWrongStoreId() throws Exception {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setUsername("admin");
        req.setPassword("admin123!");
        req.setStoreId("00000000-0000-0000-0000-000000000000");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().is4xxClientError());
    }

    @Test
    @Order(5)
    void shouldGetCurrentUserWithValidToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("admin"));
    }

    @Test
    @Order(6)
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(7)
    void shouldRefreshTokenSuccessfully() throws Exception {
        AuthDtos.RefreshRequest req = new AuthDtos.RefreshRequest();
        req.setRefreshToken(refreshToken);

        String response = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andReturn()
            .getResponse()
            .getContentAsString();

        accessToken = objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    @Order(8)
    void shouldRejectInvalidRefreshToken() throws Exception {
        AuthDtos.RefreshRequest req = new AuthDtos.RefreshRequest();
        req.setRefreshToken("completely.invalid.token");

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().is4xxClientError());
    }

    @Test
    @Order(9)
    void shouldNotAllowDoubleInitialization() throws Exception {
        SetupRequest req = new SetupRequest();
        req.setStoreName("Another Store");
        req.setAdminUsername("admin2");
        req.setAdminPassword("admin123!");
        req.setAdminFullName("Admin 2");

        mockMvc.perform(post("/api/v1/setup/initialize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnprocessableEntity());
    }
}