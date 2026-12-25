package com.electrofurniture.retail.products;

import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    private static String accessToken;
    private static String productId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            String storeId;
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Product Test Store");
                setupReq.setAdminUsername("admin");
                setupReq.setAdminPassword("admin123!");
                setupReq.setAdminFullName("Admin User");

                String setupResp = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(setupReq)))
                    .andReturn().getResponse().getContentAsString();
                storeId = objectMapper.readTree(setupResp).get("storeId").asText();
            } else {
                storeId = store.getId().toString();
            }

            var loginReq = new com.electrofurniture.retail.auth.AuthDtos.LoginRequest();
            loginReq.setUsername("admin");
            loginReq.setPassword("admin123!");
            loginReq.setStoreId(storeId);

            String loginResp = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            accessToken = objectMapper.readTree(loginResp).get("accessToken").asText();
        }
    }

    @Test
    @Order(1)
    void shouldCreateProductSuccessfully() throws Exception {
        CreateProductRequest req = new CreateProductRequest();
        req.setNameAr("غسالة سامسونج 10 كغ");
        req.setNameFr("Lave-linge Samsung 10kg");
        req.setSku("WASH-SAM-001");
        req.setBarcode("6901234567890");
        req.setProductType("APPLIANCE");
        req.setPurchasePrice(new BigDecimal("45000.00"));
        req.setRetailPrice(new BigDecimal("58000.00"));
        req.setWarrantyMonths(24);
        req.setHasSerialNumber(true);

        String response = mockMvc.perform(post("/api/v1/products")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.sku").value("WASH-SAM-001"))
            .andExpect(jsonPath("$.nameAr").value("غسالة سامسونج 10 كغ"))
            .andReturn().getResponse().getContentAsString();

        productId = objectMapper.readTree(response).get("id").asText();
    }

    @Test
    @Order(2)
    void shouldFindProductById() throws Exception {
        mockMvc.perform(get("/api/v1/products/" + productId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sku").value("WASH-SAM-001"));
    }

    @Test
    @Order(3)
    void shouldFindProductByBarcode() throws Exception {
        mockMvc.perform(get("/api/v1/products/barcode/6901234567890")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sku").value("WASH-SAM-001"));
    }

    @Test
    @Order(4)
    void shouldRejectDuplicateSku() throws Exception {
        CreateProductRequest req = new CreateProductRequest();
        req.setNameAr("منتج مكرر");
        req.setSku("WASH-SAM-001");
        req.setPurchasePrice(new BigDecimal("10000.00"));
        req.setRetailPrice(new BigDecimal("15000.00"));

        mockMvc.perform(post("/api/v1/products")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isConflict());
    }

    @Test
    @Order(5)
    void shouldRejectNegativePrice() throws Exception {
        CreateProductRequest req = new CreateProductRequest();
        req.setNameAr("منتج بسعر سالب");
        req.setSku("TEST-NEG-001");
        req.setPurchasePrice(new BigDecimal("-100.00"));
        req.setRetailPrice(new BigDecimal("500.00"));

        mockMvc.perform(post("/api/v1/products")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @Order(6)
    void shouldSoftDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/v1/products/" + productId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/" + productId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }
}