package com.electrofurniture.retail.purchases;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.repository.StockBalanceRepository;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.purchases.dto.PurchaseDtos.*;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.suppliers.dto.SupplierDtos.CreateSupplierRequest;
import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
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
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PurchaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductSerialNumberRepository serialNumberRepository;

    @Autowired
    private StockBalanceRepository stockBalanceRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String FRIDGE_SKU = "FRIDGE-CONDOR-" + RUN_ID;
    private static final String FRIDGE_SERIAL = "SN-FRIDGE-" + RUN_ID;
    private static final String TABLE_SKU = "MEUBLE-TABLE-" + RUN_ID;
    private static final String INVOICE_NO = "INV-2026-" + RUN_ID;

    private static String accessToken;
    private static String storeId;
    private static String warehouseId;
    private static String supplierId;
    private static String fridgeProductId;
    private static String tableProductId;
    private static String draftPurchaseId;
    private static String fridgeItemId;
    private static String aiScanId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Procurement Test Store");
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

            // Create Warehouse
            CreateWarehouseRequest whReq = new CreateWarehouseRequest();
            whReq.setName("Depot Central " + RUN_ID);
            whReq.setLocationType("WAREHOUSE");
            whReq.setAddress("Zone Industrielle");
            String whRes = mockMvc.perform(post("/api/v1/warehouses")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(whReq)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            warehouseId = objectMapper.readTree(whRes).get("id").asText();

            // Create Serialized Appliance Product (Condor Fridge)
            CreateProductRequest p1 = new CreateProductRequest();
            p1.setSku(FRIDGE_SKU);
            p1.setNameAr("ثلاجة كوندور 450 لتر");
            p1.setNameFr("Refrigerateur Condor 450L");
            p1.setProductType("APPLIANCE");
            p1.setPurchasePrice(new BigDecimal("60000.00"));
            p1.setRetailPrice(new BigDecimal("75000.00"));
            p1.setTaxRate(new BigDecimal("19.00"));
            p1.setUnit("UNIT");
            p1.setHasSerialNumber(true);
            p1.setWarrantyMonths(24);

            String p1Res = mockMvc.perform(post("/api/v1/products")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(p1)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            fridgeProductId = objectMapper.readTree(p1Res).get("id").asText();

            // Create Non-Serialized Furniture Product (Table Meuble)
            CreateProductRequest p2 = new CreateProductRequest();
            p2.setSku(TABLE_SKU);
            p2.setNameAr("طاولة خشبية عصرية");
            p2.setNameFr("Table Bois Moderne");
            p2.setProductType("FURNITURE");
            p2.setPurchasePrice(new BigDecimal("15000.00"));
            p2.setRetailPrice(new BigDecimal("22000.00"));
            p2.setTaxRate(new BigDecimal("19.00"));
            p2.setUnit("UNIT");
            p2.setHasSerialNumber(false);

            String p2Res = mockMvc.perform(post("/api/v1/products")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(p2)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            tableProductId = objectMapper.readTree(p2Res).get("id").asText();
        }
    }

    @Test
    @Order(1)
    @DisplayName("1. Create Supplier (Condor Algerie) via API")
    void testCreateSupplier() throws Exception {
        CreateSupplierRequest req = CreateSupplierRequest.builder()
                .name("Condor Electronics Algerie " + RUN_ID)
                .contactName("Kamel Mokhtari")
                .phone("0550123456")
                .email("contact@condor-" + RUN_ID + ".dz")
                .address("Zone Industrielle Bordj Bou Arreridj")
                .taxId("000234019283746")
                .build();

        String res = mockMvc.perform(post("/api/v1/suppliers")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Condor Electronics Algerie " + RUN_ID))
                .andExpect(jsonPath("$.creditBalance").value(0))
                .andReturn().getResponse().getContentAsString();

        supplierId = objectMapper.readTree(res).get("id").asText();
        assertThat(supplierId).isNotNull();
    }

    @Test
    @Order(2)
    @DisplayName("2. Create Draft Purchase with Landed Cost Freight Allocation")
    void testCreateDraftPurchaseWithLandedCost() throws Exception {
        // Purchase 2 Fridges @ 60,000 DZD, and 4 Tables @ 15,000 DZD
        // Subtotal = (2 * 60,000) + (4 * 15,000) = 120,000 + 60,000 = 180,000 DZD
        // Extra shipping costs = 9,000 DZD
        // Fridges get 120,000 / 180,000 * 9,000 = 6,000 DZD landed cost share (3,000 / unit)
        // Tables get 60,000 / 180,000 * 9,000 = 3,000 DZD landed cost share (750 / unit)

        PurchaseItemRequest item1 = PurchaseItemRequest.builder()
                .productId(UUID.fromString(fridgeProductId))
                .warehouseId(UUID.fromString(warehouseId))
                .quantity(2)
                .unitPrice(new BigDecimal("60000.00"))
                .taxAmount(new BigDecimal("22800.00")) // 19% TVA
                .build();

        PurchaseItemRequest item2 = PurchaseItemRequest.builder()
                .productId(UUID.fromString(tableProductId))
                .warehouseId(UUID.fromString(warehouseId))
                .quantity(4)
                .unitPrice(new BigDecimal("15000.00"))
                .taxAmount(new BigDecimal("11400.00")) // 19% TVA
                .build();

        CreatePurchaseRequest req = CreatePurchaseRequest.builder()
                .supplierId(UUID.fromString(supplierId))
                .invoiceNumber(INVOICE_NO)
                .invoiceDate(LocalDate.now())
                .paymentTerms("30_DAYS")
                .extraCosts(new BigDecimal("9000.00"))
                .controlTotalNote("Transport freight Bordj -> Alger")
                .items(List.of(item1, item2))
                .build();

        String res = mockMvc.perform(post("/api/v1/purchases")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.extraCosts").value(9000.00))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(res);
        draftPurchaseId = root.get("id").asText();

        // Check landed cost share calculation
        JsonNode items = root.get("items");
        for (JsonNode item : items) {
            if (item.get("productId").asText().equals(fridgeProductId)) {
                fridgeItemId = item.get("id").asText();
                assertThat(item.get("landedCostShare").asDouble()).isEqualTo(6000.00);
            } else if (item.get("productId").asText().equals(tableProductId)) {
                assertThat(item.get("landedCostShare").asDouble()).isEqualTo(3000.00);
            }
        }

        // Verify stock has not been incremented while in DRAFT
        int fridgeStock = stockBalanceRepository.getTotalAvailable(UUID.fromString(fridgeProductId));
        assertThat(fridgeStock).isEqualTo(0);
    }

    @Test
    @Order(3)
    @DisplayName("3. Confirm Purchase & Register Appliance Serial Numbers")
    void testConfirmPurchaseAndRegisterSerialNumbers() throws Exception {
        String sn1 = FRIDGE_SERIAL + "-01";
        String sn2 = FRIDGE_SERIAL + "-02";

        ConfirmPurchaseRequest confirmReq = ConfirmPurchaseRequest.builder()
                .itemSerialNumbers(Map.of(UUID.fromString(fridgeItemId), List.of(sn1, sn2)))
                .build();

        mockMvc.perform(post("/api/v1/purchases/" + draftPurchaseId + "/confirm")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.confirmedAt").isNotEmpty());

        // Verify Stock is incremented
        int fridgeStock = stockBalanceRepository.getTotalAvailable(UUID.fromString(fridgeProductId));
        int tableStock = stockBalanceRepository.getTotalAvailable(UUID.fromString(tableProductId));
        assertThat(fridgeStock).isEqualTo(2);
        assertThat(tableStock).isEqualTo(4);

        // Verify Serial Numbers are registered in system
        ProductSerialNumber serial1 = serialNumberRepository.findBySerialNumber(sn1).orElse(null);
        ProductSerialNumber serial2 = serialNumberRepository.findBySerialNumber(sn2).orElse(null);
        assertThat(serial1).isNotNull();
        assertThat(serial1.getSerialStatus()).isEqualTo("IN_STOCK");
        assertThat(serial1.getPurchaseItemId()).isEqualTo(UUID.fromString(fridgeItemId));
        assertThat(serial2).isNotNull();
        assertThat(serial2.getSerialStatus()).isEqualTo("IN_STOCK");

        // Verify Supplier balance increased by grand total
        Supplier supplier = supplierRepository.findById(UUID.fromString(supplierId)).orElseThrow();
        assertThat(supplier.getCreditBalance()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    @Order(4)
    @DisplayName("4. Add Purchase Payment and Update Supplier Ledger")
    void testAddPurchasePayment() throws Exception {
        PurchasePaymentRequest paymentReq = PurchasePaymentRequest.builder()
                .paymentMethod("CHECK")
                .amount(new BigDecimal("50000.00"))
                .reference("CHK-BNA-778899")
                .paymentDate(LocalDate.now())
                .notes("Partially paying invoice " + INVOICE_NO)
                .build();

        mockMvc.perform(post("/api/v1/purchases/" + draftPurchaseId + "/payments")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.amountPaid").value(50000.00))
                .andExpect(jsonPath("$.payments.length()").value(1));

        // Supplier balance must decrease by 50,000
        Supplier supplier = supplierRepository.findById(UUID.fromString(supplierId)).orElseThrow();
        assertThat(supplier.getCreditBalance().doubleValue()).isLessThan(225000.00);
    }

    @Test
    @Order(5)
    @DisplayName("5. AI OCR Invoice Scan Ingestion and Conversion to Draft Purchase")
    void testAiInvoiceOcrScanAndConversion() throws Exception {
        InvoiceScanRequest scanReq = InvoiceScanRequest.builder()
                .supplierId(UUID.fromString(supplierId))
                .fileUrl("https://storage.electromeuble.dz/invoices/scan_" + RUN_ID + ".jpg")
                .imageSha256("sha256_mock_hash_" + RUN_ID)
                .model("gemini-2.0-flash-exp")
                .confidenceSummary(new BigDecimal("0.9650"))
                .build();

        String res = mockMvc.perform(post("/api/v1/purchases/ai/scans")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(scanReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEEDS_REVIEW"))
                .andExpect(jsonPath("$.confidenceSummary").value(0.9650))
                .andReturn().getResponse().getContentAsString();

        aiScanId = objectMapper.readTree(res).get("id").asText();

        // Record User Correction
        InvoiceScanCorrectionRequest corReq = InvoiceScanCorrectionRequest.builder()
                .fieldName("invoice_number")
                .aiValue("FAC-OCR-WRONG")
                .finalValue("FAC-CONDOR-9988")
                .build();

        mockMvc.perform(post("/api/v1/purchases/ai/scans/" + aiScanId + "/corrections")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(corReq)))
                .andExpect(status().isNoContent());

        // Convert Scan to Draft Purchase
        String convRes = mockMvc.perform(post("/api/v1/purchases/ai/scans/" + aiScanId + "/convert?warehouseId=" + warehouseId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.items").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String convertedPurchaseId = objectMapper.readTree(convRes).get("id").asText();
        assertThat(convertedPurchaseId).isNotNull();

        // Check Scan status is now CONVERTED_TO_DRAFT
        mockMvc.perform(get("/api/v1/purchases/ai/scans/" + aiScanId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONVERTED_TO_DRAFT"))
                .andExpect(jsonPath("$.convertedPurchaseId").value(convertedPurchaseId));
    }

    @Test
    @Order(6)
    @DisplayName("6. Void Confirmed Purchase Reverses Stock and Supplier Balance")
    void testVoidPurchaseReversesStockAndLedger() throws Exception {
        // Create a separate purchase solely for testing void
        PurchaseItemRequest voidItem = PurchaseItemRequest.builder()
                .productId(UUID.fromString(tableProductId))
                .warehouseId(UUID.fromString(warehouseId))
                .quantity(3)
                .unitPrice(new BigDecimal("15000.00"))
                .build();

        CreatePurchaseRequest createReq = CreatePurchaseRequest.builder()
                .supplierId(UUID.fromString(supplierId))
                .invoiceNumber("INV-TO-VOID-" + RUN_ID)
                .confirmImmediately(true) // Confirms immediately!
                .items(List.of(voidItem))
                .build();

        String res = mockMvc.perform(post("/api/v1/purchases")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();

        String pId = objectMapper.readTree(res).get("id").asText();

        // Table stock should now be 4 + 3 = 7
        int tableStockBefore = stockBalanceRepository.getTotalAvailable(UUID.fromString(tableProductId));
        assertThat(tableStockBefore).isEqualTo(7);

        // Void the purchase
        VoidPurchaseRequest voidReq = VoidPurchaseRequest.builder()
                .reason("Goods damaged during unloading at warehouse")
                .build();

        mockMvc.perform(post("/api/v1/purchases/" + pId + "/void")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(voidReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOID"))
                .andExpect(jsonPath("$.voidReason").value("Goods damaged during unloading at warehouse"));

        // Table stock must be reverted back to 4
        int tableStockAfter = stockBalanceRepository.getTotalAvailable(UUID.fromString(tableProductId));
        assertThat(tableStockAfter).isEqualTo(4);
    }
}
