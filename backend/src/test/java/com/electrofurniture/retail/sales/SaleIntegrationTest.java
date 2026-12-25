package com.electrofurniture.retail.sales;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.cash.dto.CashDtos.CloseRegisterRequest;
import com.electrofurniture.retail.cash.dto.CashDtos.OpenRegisterRequest;
import com.electrofurniture.retail.customers.dto.CustomerDtos.CreateCustomerRequest;
import com.electrofurniture.retail.installments.dto.InstallmentDtos.RecordInstallmentPaymentRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockAdjustRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.products.dto.SerialDtos.RegisterSerialsRequest;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.sales.dto.SaleDtos.*;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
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
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SaleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductSerialNumberRepository serialNumberRepository;

    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String TV_SKU = "TV-SAM-" + RUN_ID;
    private static final String TV_SERIAL = "TV-SN-" + RUN_ID;
    private static final String BED_SKU = "FURN-BED-" + RUN_ID;

    private static String accessToken;
    private static String storeId;
    private static String warehouseId;
    private static String customerId;
    private static String applianceProductId;
    private static String furnitureProductId;
    private static String registerId;
    private static String cashSaleId;
    private static String installmentSaleId;
    private static String firstInstallmentId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("POS Test Store");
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

            // Create Warehouse for testing
            CreateWarehouseRequest w = new CreateWarehouseRequest();
            w.setName("معرض نقطة البيع الرئيسي " + RUN_ID);
            w.setLocationType("MAIN_STORE");
            w.setAddress("وسط المدينة");

            String wRes = mockMvc.perform(post("/api/v1/warehouses")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(w)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

            warehouseId = objectMapper.readTree(wRes).get("id").asText();

            // Create Appliance Product (TV 65")
            CreateProductRequest tvReq = new CreateProductRequest();
            tvReq.setNameAr("تلفاز سامسونج 65 بوصة QLED");
            tvReq.setNameFr("Téléviseur Samsung 65 QLED");
            tvReq.setSku(TV_SKU);
            tvReq.setProductType("APPLIANCE");
            tvReq.setPurchasePrice(new BigDecimal("120000.00"));
            tvReq.setRetailPrice(new BigDecimal("155000.00"));
            tvReq.setHasSerialNumber(true);
            tvReq.setWarrantyMonths(24);

            String tvRes = mockMvc.perform(post("/api/v1/products")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(tvReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
            applianceProductId = objectMapper.readTree(tvRes).get("id").asText();

            // Register Serial Number
            RegisterSerialsRequest snReq = new RegisterSerialsRequest();
            snReq.setSerialNumbers(List.of(TV_SERIAL));
            mockMvc.perform(post("/api/v1/products/" + applianceProductId + "/serials")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(snReq)))
                .andExpect(status().isCreated());

            // Adjust stock of TV (10 units)
            StockAdjustRequest adjTv = new StockAdjustRequest();
            adjTv.setProductId(UUID.fromString(applianceProductId));
            adjTv.setWarehouseId(UUID.fromString(warehouseId));
            adjTv.setQuantityChange(10);
            adjTv.setUnitCost(new BigDecimal("120000.00"));
            adjTv.setNotes("رصيد أجهزة التلفاز");
            mockMvc.perform(post("/api/v1/stock/adjust")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(adjTv)))
                .andExpect(status().isOk());

            // Create Furniture Product (Bedroom Set)
            CreateProductRequest bedReq = new CreateProductRequest();
            bedReq.setNameAr("غرفة نوم ملكية خشب طبيعي");
            bedReq.setNameFr("Chambre à coucher Royale Bois");
            bedReq.setSku(BED_SKU);
            bedReq.setProductType("FURNITURE");
            bedReq.setPurchasePrice(new BigDecimal("220000.00"));
            bedReq.setRetailPrice(new BigDecimal("300000.00"));
            bedReq.setHasSerialNumber(false);

            String bedRes = mockMvc.perform(post("/api/v1/products")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(bedReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
            furnitureProductId = objectMapper.readTree(bedRes).get("id").asText();

            // Adjust stock of Bedroom set (5 units)
            StockAdjustRequest adjBed = new StockAdjustRequest();
            adjBed.setProductId(UUID.fromString(furnitureProductId));
            adjBed.setWarehouseId(UUID.fromString(warehouseId));
            adjBed.setQuantityChange(5);
            adjBed.setUnitCost(new BigDecimal("220000.00"));
            adjBed.setNotes("رصيد غرف النوم");
            mockMvc.perform(post("/api/v1/stock/adjust")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(adjBed)))
                .andExpect(status().isOk());
        }
    }

    @Test
    @Order(1)
    void shouldCreateCustomerSuccessfully() throws Exception {
        CreateCustomerRequest req = new CreateCustomerRequest();
        req.setName("أحمد بن علي الزياني");
        req.setPhone1("0555123456");
        req.setCity("سطيف");
        req.setAddress("حي 500 مسكن");
        req.setCreditLimit(new BigDecimal("500000.00"));

        String res = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.name").value("أحمد بن علي الزياني"))
            .andExpect(jsonPath("$.creditBalance").value(0))
            .andReturn().getResponse().getContentAsString();

        customerId = objectMapper.readTree(res).get("id").asText();
    }

    @Test
    @Order(2)
    void shouldOpenCashRegisterSuccessfully() throws Exception {
        OpenRegisterRequest req = new OpenRegisterRequest();
        req.setOpeningBalance(new BigDecimal("50000.00"));
        req.setNotes("صندوق وردية الصباح");

        String res = mockMvc.perform(post("/api/v1/cash/register/open")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andExpect(jsonPath("$.openingBalance").value(50000.0))
            .andExpect(jsonPath("$.expectedBalance").value(50000.0))
            .andReturn().getResponse().getContentAsString();

        registerId = objectMapper.readTree(res).get("id").asText();
    }

    @Test
    @Order(3)
    void shouldCreateCashSaleWithApplianceSerialNumber() throws Exception {
        CreateSaleRequest req = new CreateSaleRequest();
        req.setWarehouseId(UUID.fromString(warehouseId));
        req.setCustomerId(UUID.fromString(customerId));
        req.setNotes("بيع نقدي لجهاز تلفاز مع رقم تسلسلي");

        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(UUID.fromString(applianceProductId));
        item.setSerialNumber(TV_SERIAL);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("155000.00"));
        req.setItems(List.of(item));

        SalePaymentRequest payment = new SalePaymentRequest();
        payment.setPaymentMethod("CASH");
        payment.setAmount(new BigDecimal("155000.00"));
        req.setPayments(List.of(payment));

        String res = mockMvc.perform(post("/api/v1/sales")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.invoiceNumber").exists())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.paymentStatus").value("PAID"))
            .andExpect(jsonPath("$.grandTotal").value(155000.0))
            .andExpect(jsonPath("$.amountPaid").value(155000.0))
            .andExpect(jsonPath("$.amountRemaining").value(0.0))
            .andExpect(jsonPath("$.items[0].serialNumber").value(TV_SERIAL))
            .andReturn().getResponse().getContentAsString();

        cashSaleId = objectMapper.readTree(res).get("id").asText();

        // Verify serial number status is now SOLD
        ProductSerialNumber sn = serialNumberRepository.findBySerialNumber(TV_SERIAL).orElseThrow();
        assertThat(sn.getSerialStatus()).isEqualTo("SOLD");
        assertThat(sn.getCustomerId()).isEqualTo(UUID.fromString(customerId));

        // Verify stock decreased from 10 to 9
        mockMvc.perform(get("/api/v1/stock/" + applianceProductId + "/available")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(content().string("9"));

        // Verify cash register expected balance increased (50,000 + 155,000 = 205,000)
        mockMvc.perform(get("/api/v1/cash/register/current")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.expectedBalance").value(205000.0));
    }

    @Test
    @Order(4)
    void shouldCreateInstallmentSaleSuccessfully() throws Exception {
        CreateSaleRequest req = new CreateSaleRequest();
        req.setWarehouseId(UUID.fromString(warehouseId));
        req.setCustomerId(UUID.fromString(customerId));
        req.setNotes("بيع غرفة نوم بالتقسيط");

        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(UUID.fromString(furnitureProductId));
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("300000.00"));
        req.setItems(List.of(item));

        // Down payment of 60,000 DZD paid in cash
        SalePaymentRequest downPay = new SalePaymentRequest();
        downPay.setPaymentMethod("CASH");
        downPay.setAmount(new BigDecimal("60000.00"));
        req.setPayments(List.of(downPay));

        // 4 installments of 60,000 DZD remaining (total remaining 240,000)
        InstallmentPlanRequest planReq = new InstallmentPlanRequest();
        planReq.setDownPayment(new BigDecimal("60000.00"));
        planReq.setNumInstallments(4);
        planReq.setFrequency("MONTHLY");
        planReq.setFirstDueDate(LocalDate.now().plusMonths(1));
        req.setInstallmentPlan(planReq);

        String res = mockMvc.perform(post("/api/v1/sales")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.paymentStatus").value("INSTALLMENT"))
            .andExpect(jsonPath("$.grandTotal").value(300000.0))
            .andExpect(jsonPath("$.amountPaid").value(60000.0))
            .andExpect(jsonPath("$.amountRemaining").value(240000.0))
            .andReturn().getResponse().getContentAsString();

        installmentSaleId = objectMapper.readTree(res).get("id").asText();

        // Verify stock decreased from 5 to 4
        mockMvc.perform(get("/api/v1/stock/" + furnitureProductId + "/available")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(content().string("4"));

        // Verify customer credit balance reflects the debt (240,000 DZD)
        mockMvc.perform(get("/api/v1/customers/" + customerId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.creditBalance").value(240000.0));

        // Verify plan was created with 4 installments
        String planRes = mockMvc.perform(get("/api/v1/installments/sales/" + installmentSaleId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.numInstallments").value(4))
            .andExpect(jsonPath("$.remainingAmount").value(240000.0))
            .andExpect(jsonPath("$.installments.length()").value(4))
            .andExpect(jsonPath("$.installments[0].amountDue").value(60000.0))
            .andExpect(jsonPath("$.installments[0].status").value("DUE"))
            .andReturn().getResponse().getContentAsString();

        JsonNode planNode = objectMapper.readTree(planRes);
        firstInstallmentId = planNode.get("installments").get(0).get("id").asText();
    }

    @Test
    @Order(5)
    void shouldCollectInstallmentPaymentSuccessfully() throws Exception {
        RecordInstallmentPaymentRequest payReq = new RecordInstallmentPaymentRequest();
        payReq.setAmount(new BigDecimal("60000.00"));
        payReq.setPaymentMethod("CASH");
        payReq.setReference("REC-INST-001");

        mockMvc.perform(post("/api/v1/installments/" + firstInstallmentId + "/pay")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.installments[0].status").value("PAID"))
            .andExpect(jsonPath("$.installments[0].amountPaid").value(60000.0));

        // Verify customer debt decreased by 60,000 (from 240,000 to 180,000 DZD)
        mockMvc.perform(get("/api/v1/customers/" + customerId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.creditBalance").value(180000.0));
    }

    @Test
    @Order(6)
    void shouldCloseCashRegisterWithDifferenceCalculation() throws Exception {
        // Expected balance: 50,000 (open) + 155,000 (sale) + 60,000 (down pay) + 60,000 (inst pay) = 325,000 DZD
        CloseRegisterRequest req = new CloseRegisterRequest();
        req.setActualBalance(new BigDecimal("325000.00"));
        req.setNotes("مطابقة الصندوق بنجاح دون أي فارق");

        mockMvc.perform(post("/api/v1/cash/register/" + registerId + "/close")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLOSED"))
            .andExpect(jsonPath("$.expectedBalance").value(325000.0))
            .andExpect(jsonPath("$.actualBalance").value(325000.0))
            .andExpect(jsonPath("$.difference").value(0.0));
    }

    @Test
    @Order(7)
    void shouldVoidCashSaleAndRestoreStockAndSerialNumber() throws Exception {
        VoidSaleRequest req = new VoidSaleRequest();
        req.setReason("إرجاع الزبون للجهاز فوراً");

        mockMvc.perform(post("/api/v1/sales/" + cashSaleId + "/void")
                .header("Authorization", "Bearer " + accessToken)
                .param("warehouseId", warehouseId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("VOID"));

        // Verify stock is restored to 10
        mockMvc.perform(get("/api/v1/stock/" + applianceProductId + "/available")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(content().string("10"));

        // Verify serial number is returned to IN_STOCK
        ProductSerialNumber sn = serialNumberRepository.findBySerialNumber(TV_SERIAL).orElseThrow();
        assertThat(sn.getSerialStatus()).isEqualTo("IN_STOCK");
        assertThat(sn.getSoldAt()).isNull();
    }
}
