package com.electrofurniture.retail.users;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.dto.StoreDtos.UpdateStoreRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.dto.UserDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    private static String accessToken;
    private static String storeId;
    private static String createdUserId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("User Test Store");
                setupReq.setAdminUsername("admin");
                setupReq.setAdminPassword("admin123!");
                setupReq.setAdminFullName("Admin User");

                String res = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(setupReq)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

                storeId = objectMapper.readTree(res).get("storeId").asText();
            } else {
                storeId = store.getId().toString();
            }

            LoginRequest loginReq = new LoginRequest();
            loginReq.setStoreId(storeId);
            loginReq.setUsername("admin");
            loginReq.setPassword("admin123!");

            String loginRes = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            accessToken = objectMapper.readTree(loginRes).get("accessToken").asText();
        }
    }

    @Test
    @Order(1)
    void shouldListRolesSuccessfully() throws Exception {
        mockMvc.perform(get("/api/v1/roles")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(2)
    void shouldCreateUserSuccessfully() throws Exception {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("seller1");
        req.setPassword("Seller123!");
        req.setFullName("Ahmed Seller");
        req.setPhone("0551234567");
        req.setEmail("seller1@test.com");
        req.setRoles(Set.of("SELLER"));

        String res = mockMvc.perform(post("/api/v1/users")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.username").value("seller1"))
            .andExpect(jsonPath("$.fullName").value("Ahmed Seller"))
            .andReturn().getResponse().getContentAsString();

        createdUserId = objectMapper.readTree(res).get("id").asText();
    }

    @Test
    @Order(3)
    void shouldRejectDuplicateUsername() throws Exception {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("seller1");
        req.setPassword("Seller123!");
        req.setFullName("Another Seller");
        req.setRoles(Set.of("SELLER"));

        mockMvc.perform(post("/api/v1/users")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isConflict());
    }

    @Test
    @Order(4)
    void shouldListUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    @Order(5)
    void shouldUpdateUser() throws Exception {
        UpdateUserRequest req = new UpdateUserRequest();
        req.setFullName("Ahmed Benali Updated");
        req.setPhone("0559998877");
        req.setEmail("ahmed.benali@test.com");
        req.setActive(true);
        req.setRoles(Set.of("SELLER"));

        mockMvc.perform(put("/api/v1/users/" + createdUserId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Ahmed Benali Updated"))
            .andExpect(jsonPath("$.phone").value("0559998877"));
    }

    @Test
    @Order(6)
    void shouldChangePasswordSuccessfully() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setCurrentPassword("Seller123!");
        req.setNewPassword("NewPassword456!");

        // First login as seller1 to get seller token
        LoginRequest loginReq = new LoginRequest();
        loginReq.setStoreId(storeId);
        loginReq.setUsername("seller1");
        loginReq.setPassword("Seller123!");

        String sellerLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        String sellerToken = objectMapper.readTree(sellerLoginRes).get("accessToken").asText();

        // Change password
        mockMvc.perform(put("/api/v1/users/" + createdUserId + "/password")
                .header("Authorization", "Bearer " + sellerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());

        // Verify login with new password
        loginReq.setPassword("NewPassword456!");
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
            .andExpect(status().isOk());
    }

    @Test
    @Order(7)
    void shouldGetAndUpdateStoreProfile() throws Exception {
        mockMvc.perform(get("/api/v1/store/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(storeId));

        UpdateStoreRequest updateReq = new UpdateStoreRequest();
        updateReq.setName("Electro Meuble Pro El Eulma");
        updateReq.setAddress("Rue de Commerce, El Eulma, Setif");
        updateReq.setPhone("036123456");
        updateReq.setTaxId("0019283746554");
        updateReq.setSettings(Map.of("currency", "DZD", "receiptHeader", "Bienvenue chez ElectroMeuble"));

        mockMvc.perform(put("/api/v1/store/me")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Electro Meuble Pro El Eulma"))
            .andExpect(jsonPath("$.phone").value("036123456"));
    }

    @Test
    @Order(8)
    void shouldRetrieveAuditLogs() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @Order(9)
    void shouldSoftDeleteUser() throws Exception {
        mockMvc.perform(delete("/api/v1/users/" + createdUserId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/" + createdUserId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }
}
