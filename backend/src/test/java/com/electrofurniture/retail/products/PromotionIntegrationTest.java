package com.electrofurniture.retail.products;

import com.electrofurniture.retail.audit.repository.AuditLogRepository;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.inventory.entity.StockBalance;
import com.electrofurniture.retail.inventory.entity.Warehouse;
import com.electrofurniture.retail.inventory.repository.StockBalanceRepository;
import com.electrofurniture.retail.inventory.repository.WarehouseRepository;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.ProductResponse;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.service.ProductService;
import com.electrofurniture.retail.sales.dto.SaleDtos.CreateSaleRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SaleItemRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SaleResponse;
import com.electrofurniture.retail.sales.service.SaleService;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.Role;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.RoleRepository;
import com.electrofurniture.retail.users.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PromotionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private StoreRepository storeRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private WarehouseRepository warehouseRepository;
    @Autowired private ProductService productService;
    @Autowired private SaleService saleService;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private StockBalanceRepository stockBalanceRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // Shared state – guards re-entry across the 6 ordered test methods
    private static String accessToken;
    private static UUID storeId;
    private static UUID warehouseId;
    private static User adminUser;
    private static User cashierUser;
    // Unique suffix per JVM run: prevents SKU ConflictException on persistent test DB
    private static final String RUN = java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();

    @BeforeEach
    void setupContext() throws Exception {
        if (accessToken != null) return;

        // ── 1. Ensure a store that has admin_promo ───────────────────────────────
        Store targetStore = storeRepository.findAll().stream()
            .filter(s -> userRepository
                .findByUsernameAndStoreIdAndDeletedAtIsNull("admin_promo", s.getId()).isPresent())
            .findFirst()
            .orElse(null);

        if (targetStore == null) {
            if (storeRepository.count() == 0) {
                // Fresh DB: use /initialize to properly seed roles + permissions
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Promo Test Store");
                setupReq.setAdminUsername("admin_promo");
                setupReq.setAdminPassword("admin123!");
                setupReq.setAdminFullName("Admin Promo");

                String resp = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(setupReq)))
                    .andReturn().getResponse().getContentAsString();
                storeId = UUID.fromString(objectMapper.readTree(resp).get("storeId").asText());
                targetStore = storeRepository.findById(storeId).orElseThrow();
            } else {
                // Store exists but admin_promo does not – inject it directly
                targetStore = storeRepository.findAll().get(0);
                storeId = targetStore.getId();

                Role ownerRole = roleRepository.findByNameAndStoreId("OWNER", storeId)
                    .orElseGet(() -> {
                        Role r = new Role();
                        r.setStoreId(storeId);
                        r.setName("OWNER");
                        r.setDescription("Owner");
                        return roleRepository.save(r);
                    });

                User admin = new User();
                admin.setStore(targetStore);
                admin.setUsername("admin_promo");
                admin.setFullName("Admin Promo");
                admin.setPasswordHash(passwordEncoder.encode("admin123!"));
                admin.getRoles().add(ownerRole);
                userRepository.save(admin);
            }
        }

        storeId = targetStore.getId();

        // ── 2. Ensure a warehouse exists for stock movements ─────────────────────
        List<Warehouse> warehouses = warehouseRepository.findByStoreIdAndActiveTrue(storeId);
        if (warehouses.isEmpty()) {
            Warehouse wh = new Warehouse();
            wh.setStore(targetStore);
            wh.setName("Main Warehouse");
            wh.setActive(true);
            wh = warehouseRepository.save(wh);
            warehouseId = wh.getId();
        } else {
            warehouseId = warehouses.get(0).getId();
        }

        // ── 3. Login ──────────────────────────────────────────────────────────────
        var loginReq = new com.electrofurniture.retail.auth.AuthDtos.LoginRequest();
        loginReq.setUsername("admin_promo");
        loginReq.setPassword("admin123!");
        loginReq.setStoreId(storeId.toString());

        String loginResp = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        accessToken = objectMapper.readTree(loginResp).get("accessToken").asText();
        adminUser = userRepository.findByUsernameAndStoreIdAndDeletedAtIsNull("admin_promo", storeId).orElseThrow();

        // ── 4. Ensure CASHIER role + cashier user ─────────────────────────────────
        Store finalStore = storeRepository.findById(storeId).orElseThrow();
        Role cashierRole = roleRepository.findByNameAndStoreId("CASHIER", storeId).orElse(null);
        if (cashierRole == null) {
            cashierRole = new Role();
            cashierRole.setStoreId(storeId);
            cashierRole.setName("CASHIER");
            cashierRole.setDescription("Cashier – no SALE_BELOW_COST");
            cashierRole = roleRepository.save(cashierRole);
        }

        cashierUser = userRepository.findByUsernameAndStoreIdAndDeletedAtIsNull("cashier_promo", storeId).orElse(null);
        if (cashierUser == null) {
            cashierUser = new User();
            cashierUser.setStore(finalStore);
            cashierUser.setUsername("cashier_promo");
            cashierUser.setPasswordHash(passwordEncoder.encode("cashier123!"));
            cashierUser.setFullName("Cashier Test");
            cashierUser.getRoles().add(cashierRole);
            cashierUser = userRepository.save(cashierUser);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Tests
    // ─────────────────────────────────────────────────────────────────────────────

    @Test
    @Order(1)
    void shouldCreateProductWithValidPromotionAndLogAudit() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminUser, null, adminUser.getAuthorities()));

        CreateProductRequest req = new CreateProductRequest();
        req.setSku("PROMO-ACT-" + RUN);
        req.setNameAr("شاشة سامسونج عرض ترويجي");
        req.setProductType("APPLIANCE");
        req.setPurchasePrice(new BigDecimal("40000.00"));
        req.setRetailPrice(new BigDecimal("60000.00"));
        req.setDiscountPrice(new BigDecimal("50000.00"));
        req.setPromoStart(Instant.now().minus(2, ChronoUnit.DAYS));
        req.setPromoEnd(Instant.now().plus(5, ChronoUnit.DAYS));
        req.setPromoActive(true);

        ProductResponse res = productService.createProduct(storeId, req, adminUser);

        assertNotNull(res.getId());
        assertTrue(res.isPromotionValid(), "Promotion should be valid within period");
        assertEquals(new BigDecimal("50000.00"), res.getEffectivePrice());

        boolean auditFound = auditLogRepository
                .findByStoreIdOrderByCreatedAtDesc(storeId, PageRequest.of(0, 20))
                .stream().anyMatch(l -> "PROMOTION_CREATED".equals(l.getAction())
                                    && res.getId().equals(l.getEntityId()));
        assertTrue(auditFound, "PROMOTION_CREATED should be recorded in audit log");
    }

    @Test
    @Order(2)
    void expiredPromotionShouldNotBeApplied() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminUser, null, adminUser.getAuthorities()));

        CreateProductRequest req = new CreateProductRequest();
        req.setSku("PROMO-EXP-" + RUN);
        req.setNameAr("مكيف هواء عرض منتهي");
        req.setProductType("APPLIANCE");
        req.setPurchasePrice(new BigDecimal("30000.00"));
        req.setRetailPrice(new BigDecimal("45000.00"));
        req.setDiscountPrice(new BigDecimal("38000.00"));
        req.setPromoStart(Instant.now().minus(10, ChronoUnit.DAYS));
        req.setPromoEnd(Instant.now().minus(2, ChronoUnit.DAYS));
        req.setPromoActive(true);

        ProductResponse res = productService.createProduct(storeId, req, adminUser);

        assertFalse(res.isPromotionValid(), "Expired promotion must NOT be valid");
        assertEquals(new BigDecimal("45000.00"), res.getEffectivePrice(),
                "Effective price must fallback to retail price");

        // Cashier attempts sale at expired promo price – SaleService must enforce retail price.
        // Supply warehouseId so InventoryService doesn't get a null id.
        CreateSaleRequest saleReq = new CreateSaleRequest();
        saleReq.setCustomerId(null);
        saleReq.setWarehouseId(warehouseId);

        SaleItemRequest itemReq = new SaleItemRequest();
        itemReq.setProductId(res.getId());
        itemReq.setQuantity(1);
        itemReq.setUnitPrice(new BigDecimal("38000.00")); // expired promo price
        saleReq.setItems(List.of(itemReq));

        // Seed 10 units so InventoryService's stock check passes
        Product productEntity = productRepository.findById(res.getId()).orElseThrow();
        Warehouse warehouse = warehouseRepository.findById(warehouseId).orElseThrow();
        StockBalance bal = new StockBalance();
        bal.setProduct(productEntity);
        bal.setWarehouse(warehouse);
        bal.setQuantityPhysical(10);
        bal.setQuantityReserved(0);
        bal.setQuantityAvailable(10);
        stockBalanceRepository.save(bal);

        // Auth as cashier for the sale (cashier has SALE permission but not SALE_BELOW_COST)
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(cashierUser, null, cashierUser.getAuthorities()));

        SaleResponse saleRes = saleService.createSale(storeId, saleReq, cashierUser);

        assertEquals(0, new BigDecimal("45000.00").compareTo(saleRes.getGrandTotal()),
                "Sale must enforce effective retail price when promo is expired for cashier");
    }

    @Test
    @Order(3)
    void futurePromotionShouldNotBeApplied() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminUser, null, adminUser.getAuthorities()));

        CreateProductRequest req = new CreateProductRequest();
        req.setSku("PROMO-FUT-" + RUN);
        req.setNameAr("طاولة سفرة عرض مستقبلي");
        req.setProductType("FURNITURE");
        req.setPurchasePrice(new BigDecimal("20000.00"));
        req.setRetailPrice(new BigDecimal("35000.00"));
        req.setDiscountPrice(new BigDecimal("28000.00"));
        req.setPromoStart(Instant.now().plus(3, ChronoUnit.DAYS));
        req.setPromoEnd(Instant.now().plus(10, ChronoUnit.DAYS));
        req.setPromoActive(true);

        ProductResponse res = productService.createProduct(storeId, req, adminUser);

        assertFalse(res.isPromotionValid(), "Future promotion must NOT be valid currently");
        assertEquals(new BigDecimal("35000.00"), res.getEffectivePrice(),
                "Effective price must be retail price for future promo");
    }

    @Test
    @Order(4)
    void belowCostPromotionShouldBeRejectedWithoutPermission() {
        // Authenticate as a user that has PRODUCT_CREATE but NOT SALE_BELOW_COST.
        // We achieve this by authenticating adminUser with a restricted authority set.
        var restrictedAuthorities = Set.of(
            new SimpleGrantedAuthority("PRODUCT_CREATE"),
            new SimpleGrantedAuthority("PRODUCT_VIEW")
            // SALE_BELOW_COST intentionally omitted
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminUser, null, restrictedAuthorities));

        CreateProductRequest req = new CreateProductRequest();
        req.setSku("PROMO-LOSS-" + RUN);
        req.setNameAr("خزانة بيع بأقل من التكلفة");
        req.setProductType("FURNITURE");
        req.setPurchasePrice(new BigDecimal("50000.00"));
        req.setRetailPrice(new BigDecimal("70000.00"));
        req.setDiscountPrice(new BigDecimal("45000.00")); // below purchase cost
        req.setPromoActive(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
                productService.createProduct(storeId, req, adminUser));

        assertEquals("PROMO_BELOW_COST", ex.getCode(),
                "Should reject below-cost promotion without SALE_BELOW_COST permission");
    }

    @Test
    @Order(5)
    void promoExceedingRetailPriceShouldBeRejected() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminUser, null, adminUser.getAuthorities()));

        CreateProductRequest req = new CreateProductRequest();
        req.setSku("PROMO-ERR-" + RUN);
        req.setNameAr("منتج سعر ترويجي غير منطقي");
        req.setProductType("FURNITURE");
        req.setPurchasePrice(new BigDecimal("10000.00"));
        req.setRetailPrice(new BigDecimal("20000.00"));
        req.setDiscountPrice(new BigDecimal("25000.00")); // > retail

        BusinessException ex = assertThrows(BusinessException.class, () ->
                productService.createProduct(storeId, req, adminUser));

        assertEquals("PROMO_EXCEEDS_RETAIL", ex.getCode(),
                "Should reject promo >= retail price");
    }

    @Test
    @Order(6)
    void exactDzdPercentageAndSavingsComputation() {
        BigDecimal retail = new BigDecimal("85000.00");
        BigDecimal promo  = new BigDecimal("68000.00");

        BigDecimal savings = retail.subtract(promo).setScale(2, RoundingMode.HALF_UP);
        BigDecimal pct     = savings.multiply(new BigDecimal("100.00"))
                                    .divide(retail, 2, RoundingMode.HALF_UP);

        assertEquals(new BigDecimal("17000.00"), savings);
        assertEquals(new BigDecimal("20.00"), pct);
    }
}
