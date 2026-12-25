package com.electrofurniture.retail.system;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.customers.dto.CustomerDtos.CreateCustomerRequest;
import com.electrofurniture.retail.devices.dto.DeviceDtos.*;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockAdjustRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.sync.dto.SyncDtos.*;
import com.fasterxml.jackson.databind.JsonNode;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SystemSyncIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String PRODUCT_SKU = "SYNC-MICROWAVE-" + RUN_ID;

    private static String accessToken;
    private static String storeId;
    private static String warehouseId;
    private static String productId;
    private static String customerId;
    private static String registeredDeviceId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("System & Sync Test Store");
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
    void setupBaseData_Warehouse_Product_Stock_Customer() throws Exception {
        // Create Warehouse
        CreateWarehouseRequest whReq = new CreateWarehouseRequest();
        whReq.setName("مستودع المزامنة " + RUN_ID);
        whReq.setLocationType("MAIN_STORE");
        whReq.setAddress("باتنة - حي النصر");

        String whRes = mockMvc.perform(post("/api/v1/warehouses")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(whReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        warehouseId = objectMapper.readTree(whRes).get("id").asText();

        // Create Product
        CreateProductRequest pReq = new CreateProductRequest();
        pReq.setSku(PRODUCT_SKU);
        pReq.setNameAr("مايكرويف سامسونج 23 لتر " + RUN_ID);
        pReq.setNameFr("Samsung Microwave 23L " + RUN_ID);
        pReq.setProductType("APPLIANCE");
        pReq.setPurchasePrice(new BigDecimal("15000.00"));
        pReq.setRetailPrice(new BigDecimal("22000.00"));
        pReq.setHasSerialNumber(false);

        String pRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        productId = objectMapper.readTree(pRes).get("id").asText();

        // Adjust Stock
        StockAdjustRequest adj = new StockAdjustRequest();
        adj.setWarehouseId(UUID.fromString(warehouseId));
        adj.setProductId(UUID.fromString(productId));
        adj.setQuantityChange(30);
        adj.setUnitCost(new BigDecimal("15000.00"));
        adj.setNotes("INITIAL_STOCK");

        mockMvc.perform(post("/api/v1/stock/adjust")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adj)))
                .andExpect(status().isOk());

        // Create Customer
        CreateCustomerRequest custReq = new CreateCustomerRequest();
        custReq.setName("زبون تجريبي للمزامنة " + RUN_ID);
        custReq.setPhone1("0555" + RUN_ID.replaceAll("[^0-9]", "9").substring(0, 4) + "00");
        custReq.setCity("باتنة");

        String custRes = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(custReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        customerId = objectMapper.readTree(custRes).get("id").asText();

        assertThat(warehouseId).isNotNull();
        assertThat(productId).isNotNull();
        assertThat(customerId).isNotNull();
    }

    @Test
    @Order(2)
    void deviceManagement_Register_List_Toggle_Heartbeat() throws Exception {
        String hardwareId = "POS-TERM-OFFLINE-" + RUN_ID;

        // 1. Register Device
        RegisterDeviceRequest regReq = RegisterDeviceRequest.builder()
                .deviceId(hardwareId)
                .deviceName("Caisse Principale Tablette " + RUN_ID)
                .platform("ANDROID")
                .build();

        String regRes = mockMvc.perform(post("/api/v1/devices/register")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.deviceId").value(hardwareId))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();

        registeredDeviceId = objectMapper.readTree(regRes).get("id").asText();

        // 2. List Devices
        mockMvc.perform(get("/api/v1/devices")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.deviceId == '" + hardwareId + "')]").exists());

        // 3. Toggle Device Active (Deactivate)
        mockMvc.perform(patch("/api/v1/devices/" + registeredDeviceId + "/toggle")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // 4. Toggle Device Active (Reactivate)
        mockMvc.perform(patch("/api/v1/devices/" + registeredDeviceId + "/toggle")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // 5. Heartbeat
        HeartbeatRequest hbReq = HeartbeatRequest.builder().deviceId(hardwareId).build();
        mockMvc.perform(post("/api/v1/devices/heartbeat")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hbReq)))
                .andExpect(status().isNoContent());
    }

    @Test
    @Order(3)
    void systemSettings_Get_Update_And_VerifyAuditLog() throws Exception {
        // 1. Get current settings
        mockMvc.perform(get("/api/v1/settings")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").exists());

        // 2. Update settings
        UpdateSettingsRequest updateReq = UpdateSettingsRequest.builder()
                .currency("DZD")
                .currencySymbol("د.ج")
                .invoicePrefix("FAC-")
                .returnWindowDays(30)
                .defaultVatRate(new BigDecimal("19.00"))
                .allowNegativeStock(false)
                .lowStockAlertThreshold(3)
                .build();

        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoicePrefix").value("FAC-"))
                .andExpect(jsonPath("$.returnWindowDays").value(30));

        // 3. Verify audit log entry exists for SETTINGS_UPDATED
        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("action", "SETTINGS_UPDATED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].action").value("SETTINGS_UPDATED"));
    }

    @Test
    @Order(4)
    void offlineSyncEngine_Status_Pull_Push_Idempotency() throws Exception {
        // 1. Check Sync Server Status
        mockMvc.perform(get("/api/v1/sync/status")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONLINE"))
                .andExpect(jsonPath("$.serverTime").exists());

        // 2. Pull Offline Catalog (Products, Stock, Customers, Settings)
        String pullRes = mockMvc.perform(get("/api/v1/sync/pull")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("warehouseId", warehouseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serverTime").exists())
                .andExpect(jsonPath("$.settings").exists())
                .andExpect(jsonPath("$.products").isArray())
                .andExpect(jsonPath("$.stocks").isArray())
                .andExpect(jsonPath("$.customers").isArray())
                .andReturn().getResponse().getContentAsString();

        JsonNode pullNode = objectMapper.readTree(pullRes);
        assertThat(pullNode.get("products").size()).isGreaterThanOrEqualTo(1);

        // 3. Push Offline Created Sale
        String offlineTxId = "OFFLINE-TX-" + RUN_ID;
        OfflineSale offlineSale = OfflineSale.builder()
                .clientReferenceId(offlineTxId)
                .customerId(UUID.fromString(customerId))
                .warehouseId(UUID.fromString(warehouseId))
                .deliveryFee(BigDecimal.ZERO)
                .notes("Offline sale via test POS")
                .items(List.of(
                        OfflineSaleItem.builder()
                                .productId(UUID.fromString(productId))
                                .quantity(2)
                                .unitPrice(new BigDecimal("22000.00"))
                                .discountAmount(BigDecimal.ZERO)
                                .build()
                ))
                .payments(List.of(
                        OfflinePaymentItem.builder()
                                .paymentMethod("CASH")
                                .amount(new BigDecimal("44000.00"))
                                .reference("CASH-OFFLINE-01")
                                .build()
                ))
                .build();

        SyncPushRequest pushReq = SyncPushRequest.builder()
                .deviceId("POS-TERM-OFFLINE-" + RUN_ID)
                .sales(List.of(offlineSale))
                .build();

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pushReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedCount").value(1))
                .andExpect(jsonPath("$.failedCount").value(0))
                .andExpect(jsonPath("$.results[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.results[0].invoiceNumber").exists());

        // 4. Test Idempotency: Re-pushing same offline sale should return ALREADY_SYNCED
        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pushReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("ALREADY_SYNCED"));
    }

    @Test
    @Order(5)
    void backupManagement_Info_And_ExportManifest() throws Exception {
        // 1. Get Backup Info
        mockMvc.perform(get("/api/v1/backup/info")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HEALTHY"))
                .andExpect(jsonPath("$.totalProducts").isNumber())
                .andExpect(jsonPath("$.totalCustomers").isNumber())
                .andExpect(jsonPath("$.totalSales").isNumber());

        // 2. Export Backup Manifest
        mockMvc.perform(post("/api/v1/backup/export")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backupId").exists())
                .andExpect(jsonPath("$.storeName").exists())
                .andExpect(jsonPath("$.version").value("1.0.0"))
                .andExpect(jsonPath("$.products").isArray())
                .andExpect(jsonPath("$.customers").isArray())
                .andExpect(jsonPath("$.entityCounts").isMap());

        // 3. Verify audit log entry for BACKUP_EXPORTED
        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("action", "BACKUP_EXPORTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].action").value("BACKUP_EXPORTED"));
    }
}
