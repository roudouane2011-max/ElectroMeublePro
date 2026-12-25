package com.electrofurniture.retail.warranties;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.customers.dto.CustomerDtos.CreateCustomerRequest;
import com.electrofurniture.retail.deliveries.dto.DeliveryDtos.*;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockAdjustRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.sales.dto.SaleDtos.CreateSaleRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SaleItemRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SalePaymentRequest;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.warranties.dto.WarrantyDtos.*;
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
class WarrantyDeliveryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductSerialNumberRepository serialNumberRepository;

    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String WASHER_SKU = "WASH-LG-" + RUN_ID;
    private static final String WASHER_SERIAL = "SN-LG-WASH-" + RUN_ID;
    private static final String SOFA_SKU = "SOFA-SALON-" + RUN_ID;

    private static String accessToken;
    private static String storeId;
    private static String warehouseId;
    private static String customerId;
    private static String washerProductId;
    private static String sofaProductId;
    private static String serialNumberId;
    private static String warrantyId;
    private static String claimId;
    private static String saleId;
    private static String deliveryId;

    @BeforeEach
    void setupContext() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Logistics & Warranty Store");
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
            whReq.setName("Depot Livraison " + RUN_ID);
            whReq.setLocationType("WAREHOUSE");
            whReq.setAddress("Zone Industrielle Oued Smar");
            String whRes = mockMvc.perform(post("/api/v1/warehouses")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(whReq)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            warehouseId = objectMapper.readTree(whRes).get("id").asText();

            // Create Customer
            CreateCustomerRequest custReq = new CreateCustomerRequest();
            custReq.setName("Mohamed Benali " + RUN_ID);
            custReq.setPhone1("0555123456");
            custReq.setAddress("Cite 1000 Logements, Bab Ezzouar, Alger");
            custReq.setCity("Alger");
            custReq.setCreditLimit(new BigDecimal("100000.00"));
            String custRes = mockMvc.perform(post("/api/v1/customers")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(custReq)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            customerId = objectMapper.readTree(custRes).get("id").asText();

            // Create Washing Machine (Appliance with Serial & Warranty)
            CreateProductRequest p1 = new CreateProductRequest();
            p1.setSku(WASHER_SKU);
            p1.setNameAr("غسالة إل جي 10.5 كغ بالبخار");
            p1.setNameFr("Lave-linge LG 10.5kg Steam");
            p1.setProductType("APPLIANCE");
            p1.setPurchasePrice(new BigDecimal("70000.00"));
            p1.setRetailPrice(new BigDecimal("88000.00"));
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
            washerProductId = objectMapper.readTree(p1Res).get("id").asText();

            // Register Serial Number in ProductSerialNumber
            Product p = productRepository.findById(UUID.fromString(washerProductId)).orElseThrow();
            ProductSerialNumber psn = new ProductSerialNumber();
            psn.setProduct(p);
            psn.setSerialNumber(WASHER_SERIAL);
            psn.setSerialStatus("IN_STOCK");
            psn = serialNumberRepository.save(psn);
            serialNumberId = psn.getId().toString();

            // Create Sofa (Furniture)
            CreateProductRequest p2 = new CreateProductRequest();
            p2.setSku(SOFA_SKU);
            p2.setNameAr("صالون مغربي فاخر 6 مقاعد");
            p2.setNameFr("Salon Marocain Luxe 6 Places");
            p2.setProductType("FURNITURE");
            p2.setPurchasePrice(new BigDecimal("90000.00"));
            p2.setRetailPrice(new BigDecimal("130000.00"));
            p2.setTaxRate(new BigDecimal("19.00"));
            p2.setUnit("UNIT");
            p2.setHasSerialNumber(false);

            String p2Res = mockMvc.perform(post("/api/v1/products")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(p2)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            sofaProductId = objectMapper.readTree(p2Res).get("id").asText();
        }
    }

    @Test
    @Order(1)
    @DisplayName("1. Create Warranty Certificate & Quick Serial Lookup")
    void testCreateWarrantyAndQuickLookup() throws Exception {
        CreateWarrantyRequest req = CreateWarrantyRequest.builder()
                .productId(UUID.fromString(washerProductId))
                .serialNumberId(UUID.fromString(serialNumberId))
                .customerId(UUID.fromString(customerId))
                .startDate(LocalDate.now())
                .durationMonths(24)
                .terms("Garantie officielle constructeur LG 2 ans pieces et main d'oeuvre")
                .build();

        String res = mockMvc.perform(post("/api/v1/warranties")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.durationMonths").value(24))
                .andExpect(jsonPath("$.serialNumberValue").value(WASHER_SERIAL))
                .andExpect(jsonPath("$.customerName").value("Mohamed Benali " + RUN_ID))
                .andReturn().getResponse().getContentAsString();

        warrantyId = objectMapper.readTree(res).get("id").asText();
        assertThat(warrantyId).isNotNull();

        // Perform instant serial number check
        mockMvc.perform(get("/api/v1/warranties/check?serialNumber=" + WASHER_SERIAL)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.serialNumber").value(WASHER_SERIAL))
                .andExpect(jsonPath("$.productSku").value(WASHER_SKU))
                .andExpect(jsonPath("$.customerName").value("Mohamed Benali " + RUN_ID))
                .andExpect(jsonPath("$.daysRemaining").isNumber());
    }

    @Test
    @Order(2)
    @DisplayName("2. Warranty SAV Repair Claim Lifecycle (OPEN -> IN_REPAIR -> READY -> DELIVERED)")
    void testWarrantyClaimLifecycle() throws Exception {
        // 1. Submit Claim
        CreateWarrantyClaimRequest claimReq = CreateWarrantyClaimRequest.builder()
                .problemDescription("Le tambour vibre excessivement a l'essorage et fait du bruit")
                .deviceCondition("Bon etat exterieur, sans rayure")
                .repairCenter("Centre SAV LG Bab Ezzouar")
                .claimDate(LocalDate.now())
                .build();

        String claimRes = mockMvc.perform(post("/api/v1/warranties/" + warrantyId + "/claims")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.claimNumber").isNotEmpty())
                .andExpect(jsonPath("$.receivedAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        claimId = objectMapper.readTree(claimRes).get("id").asText();

        // 2. Technician starts repair
        UpdateWarrantyClaimStatusRequest inRepairReq = UpdateWarrantyClaimStatusRequest.builder()
                .status("IN_REPAIR")
                .actionTaken("Demontage et verification des amortisseurs et roulements")
                .build();

        mockMvc.perform(put("/api/v1/warranties/claims/" + claimId + "/status")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inRepairReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REPAIR"))
                .andExpect(jsonPath("$.actionTaken").value("Demontage et verification des amortisseurs et roulements"));

        // 3. Repair completed and ready for pickup
        UpdateWarrantyClaimStatusRequest readyReq = UpdateWarrantyClaimStatusRequest.builder()
                .status("READY")
                .actionTaken("Remplacement des amortisseurs de cuve sous garantie")
                .repairCost(new BigDecimal("4500.00"))
                .build();

        mockMvc.perform(put("/api/v1/warranties/claims/" + claimId + "/status")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(readyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.repairCost").value(4500.00));

        // 4. Delivered back to customer
        UpdateWarrantyClaimStatusRequest deliveredReq = UpdateWarrantyClaimStatusRequest.builder()
                .status("DELIVERED")
                .actionTaken("Restitue au client en parfait etat de marche")
                .build();

        mockMvc.perform(put("/api/v1/warranties/claims/" + claimId + "/status")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveredReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt").isNotEmpty());
    }

    @Test
    @Order(3)
    @DisplayName("3. Create Delivery Order for a Confirmed Furniture Sale")
    void testCreateDeliveryOrder() throws Exception {
        // Adjust stock first so sale can be confirmed
        StockAdjustRequest adj = new StockAdjustRequest();
        adj.setProductId(UUID.fromString(sofaProductId));
        adj.setWarehouseId(UUID.fromString(warehouseId));
        adj.setQuantityChange(5);
        adj.setUnitCost(new BigDecimal("90000.00"));
        adj.setNotes("Opening sofa stock for delivery test");
        mockMvc.perform(post("/api/v1/stock/adjust")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(adj)))
            .andExpect(status().isOk());

        // Create Sale of Sofa
        SaleItemRequest itemReq = new SaleItemRequest();
        itemReq.setProductId(UUID.fromString(sofaProductId));
        itemReq.setQuantity(1);
        itemReq.setUnitPrice(new BigDecimal("130000.00"));

        SalePaymentRequest pmt = new SalePaymentRequest();
        pmt.setPaymentMethod("CASH");
        pmt.setAmount(new BigDecimal("130000.00"));

        CreateSaleRequest saleReq = new CreateSaleRequest();
        saleReq.setCustomerId(UUID.fromString(customerId));
        saleReq.setWarehouseId(UUID.fromString(warehouseId));
        saleReq.setItems(List.of(itemReq));
        saleReq.setPayments(List.of(pmt));

        String saleRes = mockMvc.perform(post("/api/v1/sales")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saleReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        saleId = objectMapper.readTree(saleRes).get("id").asText();

        // Create Delivery order for this sale
        CreateDeliveryRequest delReq = CreateDeliveryRequest.builder()
                .saleId(UUID.fromString(saleId))
                .scheduledDate(LocalDate.now().plusDays(1))
                .driverName("Karim Mansouri")
                .vehicle("Fourgon Renault Master 16-ALGER")
                .deliveryFee(new BigDecimal("3000.00"))
                .notes("Livraison et montage au 3eme etage sans ascenseur")
                .build();

        String delRes = mockMvc.perform(post("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.deliveryNumber").isNotEmpty())
                .andExpect(jsonPath("$.driverName").value("Karim Mansouri"))
                .andExpect(jsonPath("$.deliveryFee").value(3000.00))
                .andExpect(jsonPath("$.customerAddress").value("Cite 1000 Logements, Bab Ezzouar, Alger"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.statusHistory.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        deliveryId = objectMapper.readTree(delRes).get("id").asText();
        assertThat(deliveryId).isNotNull();
    }

    @Test
    @Order(4)
    @DisplayName("4. Delivery Tracking Status Transition & Proof of Delivery")
    void testDeliveryTrackingAndProof() throws Exception {
        // 1. Dispatch driver: OUT_FOR_DELIVERY
        UpdateDeliveryStatusRequest outReq = UpdateDeliveryStatusRequest.builder()
                .status("OUT_FOR_DELIVERY")
                .notes("Camion charge, en route vers Bab Ezzouar")
                .build();

        mockMvc.perform(put("/api/v1/deliveries/" + deliveryId + "/status")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(outReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUT_FOR_DELIVERY"))
                .andExpect(jsonPath("$.statusHistory.length()").value(2));

        // 2. Complete delivery with proof
        CompleteDeliveryRequest compReq = CompleteDeliveryRequest.builder()
                .recipientName("Mohamed Benali (Client)")
                .recipientSignatureUrl("https://storage.electromeuble.dz/signatures/sig_" + RUN_ID + ".png")
                .proofPhotoUrl("https://storage.electromeuble.dz/delivery_proofs/photo_" + RUN_ID + ".jpg")
                .notes("Colis livre et salon installe dans le salon avec succes")
                .build();

        mockMvc.perform(post("/api/v1/deliveries/" + deliveryId + "/complete")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt").isNotEmpty())
                .andExpect(jsonPath("$.recipientName").value("Mohamed Benali (Client)"))
                .andExpect(jsonPath("$.statusHistory.length()").value(3));

        // 3. Verify get by ID returns complete history
        mockMvc.perform(get("/api/v1/deliveries/" + deliveryId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.recipientSignatureUrl").isNotEmpty())
                .andExpect(jsonPath("$.proofPhotoUrl").isNotEmpty());
    }
}
