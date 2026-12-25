package com.electrofurniture.retail.inventory;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockAdjustRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockTransferRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.products.dto.SerialDtos.RegisterSerialsRequest;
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
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private com.electrofurniture.retail.products.repository.ProductRepository productRepository;

    @Autowired
    private com.electrofurniture.retail.products.repository.ProductSerialNumberRepository serialNumberRepository;

    @Autowired
    private com.electrofurniture.retail.inventory.repository.StockMovementRepository stockMovementRepository;

    @Autowired
    private com.electrofurniture.retail.inventory.repository.StockBalanceRepository stockBalanceRepository;

    private static String accessToken;
    private static String storeId;
    private static String productId;
    private static String showroomWarehouseId;
    private static String depotWarehouseId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Inventory Test Store");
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

            // Clean up serial numbers from any previous run
            List.of("LG-REF-2026-00101", "LG-REF-2026-00102", "LG-REF-2026-00103").forEach(sn -> {
                serialNumberRepository.findBySerialNumber(sn).ifPresent(serialNumberRepository::delete);
            });

            // Clean up any existing product with this SKU from prior runs
            productRepository.findBySkuAndStoreIdAndDeletedAtIsNull("REF-LG-500-NF", UUID.fromString(storeId))
                .ifPresent(p -> {
                    serialNumberRepository.deleteAll(serialNumberRepository.findByProductId(p.getId()));
                    stockMovementRepository.deleteAll(stockMovementRepository.findByProductId(p.getId()));
                    stockBalanceRepository.deleteAll(stockBalanceRepository.findByProductId(p.getId()));
                    productRepository.delete(p);
                });

            // Create a test appliance product
            CreateProductRequest prodReq = new CreateProductRequest();
            prodReq.setNameAr("ثلاجة إل جي 500 لتر نوفروست");
            prodReq.setNameFr("Réfrigérateur LG 500L NoFrost");
            prodReq.setSku("REF-LG-500-NF");
            prodReq.setBarcode("8806091234567");
            prodReq.setProductType("APPLIANCE");
            prodReq.setPurchasePrice(new BigDecimal("75000.00"));
            prodReq.setRetailPrice(new BigDecimal("98000.00"));
            prodReq.setHasSerialNumber(true);
            prodReq.setWarrantyMonths(24);

            String prodRes = mockMvc.perform(post("/api/v1/products")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

            productId = objectMapper.readTree(prodRes).get("id").asText();
        }
    }

    @Test
    @Order(1)
    void shouldCreateWarehousesSuccessfully() throws Exception {
        // Warehouse 1: Main Showroom
        CreateWarehouseRequest w1 = new CreateWarehouseRequest();
        w1.setName("معرض وسط المدينة");
        w1.setLocationType("DISPLAY_AREA");
        w1.setAddress("شارع دبي، العلمة");

        String res1 = mockMvc.perform(post("/api/v1/warehouses")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(w1)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.name").value("معرض وسط المدينة"))
            .andReturn().getResponse().getContentAsString();

        showroomWarehouseId = objectMapper.readTree(res1).get("id").asText();

        // Warehouse 2: Depot Central
        CreateWarehouseRequest w2 = new CreateWarehouseRequest();
        w2.setName("مستودع المنطقة الصناعية");
        w2.setLocationType("WAREHOUSE");
        w2.setAddress("المنطقة الصناعية، سطيف");

        String res2 = mockMvc.perform(post("/api/v1/warehouses")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(w2)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.name").value("مستودع المنطقة الصناعية"))
            .andReturn().getResponse().getContentAsString();

        depotWarehouseId = objectMapper.readTree(res2).get("id").asText();
    }

    @Test
    @Order(2)
    void shouldListWarehouses() throws Exception {
        mockMvc.perform(get("/api/v1/warehouses")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(3)
    void shouldAdjustInitialStock() throws Exception {
        StockAdjustRequest req = new StockAdjustRequest();
        req.setProductId(UUID.fromString(productId));
        req.setWarehouseId(UUID.fromString(showroomWarehouseId));
        req.setQuantityChange(50);
        req.setUnitCost(new BigDecimal("75000.00"));
        req.setNotes("رصيد افتتاحي للمخزون بالمعرض");

        mockMvc.perform(post("/api/v1/stock/adjust")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());

        // Verify available stock is now 50
        mockMvc.perform(get("/api/v1/stock/" + productId + "/available")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(content().string("50"));
    }

    @Test
    @Order(4)
    void shouldTransferStockBetweenWarehouses() throws Exception {
        StockTransferRequest req = new StockTransferRequest();
        req.setProductId(UUID.fromString(productId));
        req.setFromWarehouseId(UUID.fromString(showroomWarehouseId));
        req.setToWarehouseId(UUID.fromString(depotWarehouseId));
        req.setQuantity(20);
        req.setNotes("تحويل 20 ثلاجة للمستودع المركزي");

        mockMvc.perform(post("/api/v1/stock/transfer")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());

        // Total stock across all warehouses remains 50
        mockMvc.perform(get("/api/v1/stock/" + productId + "/available")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(content().string("50"));

        // Check balances per warehouse
        mockMvc.perform(get("/api/v1/stock/" + productId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(5)
    void shouldGetStockMovementsHistory() throws Exception {
        mockMvc.perform(get("/api/v1/stock/movements")
                .header("Authorization", "Bearer " + accessToken)
                .param("productId", productId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(3)); // 1 adjustment + 1 transfer out + 1 transfer in
    }

    @Test
    @Order(6)
    void shouldRegisterApplianceSerialNumbers() throws Exception {
        RegisterSerialsRequest req = new RegisterSerialsRequest();
        req.setSerialNumbers(List.of(
            "LG-REF-2026-00101",
            "LG-REF-2026-00102",
            "LG-REF-2026-00103"
        ));

        mockMvc.perform(post("/api/v1/products/" + productId + "/serials")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].serialNumber").value("LG-REF-2026-00101"))
            .andExpect(jsonPath("$[0].serialStatus").value("IN_STOCK"));
    }

    @Test
    @Order(7)
    void shouldRejectDuplicateSerialNumber() throws Exception {
        RegisterSerialsRequest req = new RegisterSerialsRequest();
        req.setSerialNumbers(List.of("LG-REF-2026-00101")); // already exists

        mockMvc.perform(post("/api/v1/products/" + productId + "/serials")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isConflict());
    }

    @Test
    @Order(8)
    void shouldLookupSerialNumberForPOSOrWarranty() throws Exception {
        mockMvc.perform(get("/api/v1/serials/LG-REF-2026-00102")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.serialNumber").value("LG-REF-2026-00102"))
            .andExpect(jsonPath("$.productSku").value("REF-LG-500-NF"))
            .andExpect(jsonPath("$.productNameAr").value("ثلاجة إل جي 500 لتر نوفروست"))
            .andExpect(jsonPath("$.warrantyMonths").value(24))
            .andExpect(jsonPath("$.serialStatus").value("IN_STOCK"));
    }
}
