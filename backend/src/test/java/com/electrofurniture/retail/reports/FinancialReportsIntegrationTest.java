package com.electrofurniture.retail.reports;

import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.customers.dto.CustomerDtos.CreateCustomerRequest;
import com.electrofurniture.retail.expenses.dto.ExpenseDtos.*;
import com.electrofurniture.retail.inventory.controller.InventoryController.CreateWarehouseRequest;
import com.electrofurniture.retail.inventory.controller.InventoryController.StockAdjustRequest;
import com.electrofurniture.retail.products.dto.ProductDtos.CreateProductRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.*;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.suppliers.dto.SupplierDtos.CreateSupplierRequest;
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
class FinancialReportsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String TV_SKU = "TV-SONY-65-" + RUN_ID;
    private static final String SOFA_SKU = "SOFA-LEATHER-" + RUN_ID;

    private static String accessToken;
    private static String storeId;
    private static String warehouseId;
    private static String tvProductId;
    private static String sofaProductId;
    private static String customerId;
    private static String rentCategoryId;
    private static String logisticsCategoryId;

    @BeforeEach
    void setupToken() throws Exception {
        if (accessToken == null) {
            Store store = storeRepository.findAll().stream().findFirst().orElse(null);
            if (store == null) {
                SetupRequest setupReq = new SetupRequest();
                setupReq.setStoreName("Reports Test Store");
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
    void setupBaseData_Warehouse_Products_Stock_Customer() throws Exception {
        // 1. Create Warehouse
        CreateWarehouseRequest whReq = new CreateWarehouseRequest();
        whReq.setName("مستودع التقارير " + RUN_ID);
        whReq.setLocationType("MAIN_STORE");
        whReq.setAddress("منطقة النشاطات، باتنة");

        String whRes = mockMvc.perform(post("/api/v1/warehouses")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(whReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        warehouseId = objectMapper.readTree(whRes).get("id").asText();

        // 2. Create Products
        // TV: cost 60,000 DZD, retail 85,000 DZD
        CreateProductRequest tvReq = new CreateProductRequest();
        tvReq.setSku(TV_SKU);
        tvReq.setNameAr("تلفاز سوني 65 بوصة 4K " + RUN_ID);
        tvReq.setNameFr("Sony TV 65 4K " + RUN_ID);
        tvReq.setProductType("APPLIANCE");
        tvReq.setPurchasePrice(new BigDecimal("60000.00"));
        tvReq.setRetailPrice(new BigDecimal("85000.00"));

        String tvRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tvReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        tvProductId = objectMapper.readTree(tvRes).get("id").asText();

        // Sofa: cost 45,000 DZD, retail 70,000 DZD
        CreateProductRequest sofaReq = new CreateProductRequest();
        sofaReq.setSku(SOFA_SKU);
        sofaReq.setNameAr("صالون مغربي فاخر " + RUN_ID);
        sofaReq.setNameFr("Salon Marocain " + RUN_ID);
        sofaReq.setProductType("FURNITURE");
        sofaReq.setPurchasePrice(new BigDecimal("45000.00"));
        sofaReq.setRetailPrice(new BigDecimal("70000.00"));

        String sofaRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sofaReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        sofaProductId = objectMapper.readTree(sofaRes).get("id").asText();

        // 3. Stock Adjustments (5 TVs, 4 Sofas)
        StockAdjustRequest adj1 = new StockAdjustRequest();
        adj1.setProductId(UUID.fromString(tvProductId));
        adj1.setWarehouseId(UUID.fromString(warehouseId));
        adj1.setQuantityChange(5);
        adj1.setUnitCost(new BigDecimal("60000.00"));
        adj1.setNotes("رصيد أولي تلفاز سوني");

        mockMvc.perform(post("/api/v1/stock/adjust")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adj1)))
                .andExpect(status().isOk());

        StockAdjustRequest adj2 = new StockAdjustRequest();
        adj2.setProductId(UUID.fromString(sofaProductId));
        adj2.setWarehouseId(UUID.fromString(warehouseId));
        adj2.setQuantityChange(4);
        adj2.setUnitCost(new BigDecimal("45000.00"));
        adj2.setNotes("رصيد أولي صالون");

        mockMvc.perform(post("/api/v1/stock/adjust")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adj2)))
                .andExpect(status().isOk());

        // 4. Create Supplier
        CreateSupplierRequest supReq = new CreateSupplierRequest();
        supReq.setName("مورد التجهيزات " + RUN_ID);
        supReq.setContactName("كريم المورد");
        supReq.setPhone("0550" + RUN_ID);
        supReq.setTaxId("NIF-" + RUN_ID);

        mockMvc.perform(post("/api/v1/suppliers")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(supReq)))
                .andExpect(status().isCreated());

        // 5. Create Customer
        CreateCustomerRequest custReq = new CreateCustomerRequest();
        custReq.setName("عمر تقارير " + RUN_ID);
        custReq.setPhone1("0661" + RUN_ID);
        custReq.setCreditLimit(new BigDecimal("200000.00"));

        String custRes = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(custReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        customerId = objectMapper.readTree(custRes).get("id").asText();
    }

    @Test
    @Order(2)
    void testExpensesManagement_CreateCategoriesAndRecordExpenses() throws Exception {
        // 1. Create Expense Category: Rent
        CreateExpenseCategoryRequest cat1 = new CreateExpenseCategoryRequest();
        cat1.setNameAr("إيجار المحل " + RUN_ID);
        cat1.setNameFr("Loyer Local " + RUN_ID);

        String cat1Res = mockMvc.perform(post("/api/v1/expenses/categories")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cat1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nameAr").value("إيجار المحل " + RUN_ID))
                .andReturn().getResponse().getContentAsString();
        rentCategoryId = objectMapper.readTree(cat1Res).get("id").asText();

        // 2. Create Expense Category: Logistics
        CreateExpenseCategoryRequest cat2 = new CreateExpenseCategoryRequest();
        cat2.setNameAr("نقل وتوصيل " + RUN_ID);
        cat2.setNameFr("Transport & Logistique " + RUN_ID);

        String cat2Res = mockMvc.perform(post("/api/v1/expenses/categories")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cat2)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        logisticsCategoryId = objectMapper.readTree(cat2Res).get("id").asText();

        // 3. List Categories
        mockMvc.perform(get("/api/v1/expenses/categories")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // 4. Record Expense: 5,000 DZD Rent paid in CASH
        CreateExpenseRequest exp1 = new CreateExpenseRequest();
        exp1.setCategoryId(UUID.fromString(rentCategoryId));
        exp1.setDescription("تسديد إيجار صالة العرض الشهرية " + RUN_ID);
        exp1.setAmount(new BigDecimal("5000.00"));
        exp1.setPaymentMethod("CASH");
        exp1.setExpenseDate(LocalDate.now());

        mockMvc.perform(post("/api/v1/expenses")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exp1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(5000.00))
                .andExpect(jsonPath("$.paymentMethod").value("CASH"));

        // 5. Record Expense: 3,000 DZD Logistics paid via Bank
        CreateExpenseRequest exp2 = new CreateExpenseRequest();
        exp2.setCategoryId(UUID.fromString(logisticsCategoryId));
        exp2.setDescription("تكلفة شحن البضائع من الميناء " + RUN_ID);
        exp2.setAmount(new BigDecimal("3000.00"));
        exp2.setPaymentMethod("BANK_TRANSFER");
        exp2.setReference("CHQ-987654");
        exp2.setExpenseDate(LocalDate.now());

        mockMvc.perform(post("/api/v1/expenses")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exp2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(3000.00));

        // 6. Search Expenses
        mockMvc.perform(get("/api/v1/expenses")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("categoryId", rentCategoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].amount").value(5000.00));
    }

    @Test
    @Order(3)
    void testSaleExecution_GenerateRevenueAndCOGS() throws Exception {
        // Sell 2 Sony TVs at 85,000 DZD each = 170,000 DZD (COGS = 2 * 60,000 = 120,000 DZD)
        // Customer pays 100,000 DZD down payment, 70,000 DZD installment debt
        CreateSaleRequest saleReq = new CreateSaleRequest();
        saleReq.setCustomerId(UUID.fromString(customerId));
        saleReq.setWarehouseId(UUID.fromString(warehouseId));

        SaleItemRequest itemReq = new SaleItemRequest();
        itemReq.setProductId(UUID.fromString(tvProductId));
        itemReq.setQuantity(2);
        itemReq.setUnitPrice(new BigDecimal("85000.00"));
        itemReq.setDiscountAmount(BigDecimal.ZERO);
        saleReq.setItems(List.of(itemReq));

        SalePaymentRequest payReq = new SalePaymentRequest();
        payReq.setPaymentMethod("CASH");
        payReq.setAmount(new BigDecimal("100000.00"));
        payReq.setReference("CASH-DOWN");
        saleReq.setPayments(List.of(payReq));

        InstallmentPlanRequest planReq = new InstallmentPlanRequest();
        planReq.setDownPayment(new BigDecimal("100000.00"));
        planReq.setNumInstallments(2);
        planReq.setFrequency("MONTHLY");
        planReq.setFirstDueDate(LocalDate.now().plusMonths(1));
        saleReq.setInstallmentPlan(planReq);

        String saleRes = mockMvc.perform(post("/api/v1/sales")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saleReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grandTotal").value(170000.00))
                .andExpect(jsonPath("$.amountPaid").value(100000.00))
                .andExpect(jsonPath("$.amountRemaining").value(70000.00))
                .andReturn().getResponse().getContentAsString();

        assertThat(saleRes).contains("CONFIRMED");
    }

    @Test
    @Order(4)
    void testProfitLossReport() throws Exception {
        String res = mockMvc.perform(get("/api/v1/reports/profit-loss")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode pnl = objectMapper.readTree(res);
        double rev = pnl.get("totalRevenue").asDouble();
        double cogs = pnl.get("costOfGoodsSold").asDouble();
        double grossProfit = pnl.get("grossProfit").asDouble();
        double exp = pnl.get("totalExpenses").asDouble();
        double netProfit = pnl.get("netProfit").asDouble();

        assertThat(rev).isGreaterThanOrEqualTo(170000.00);
        assertThat(cogs).isGreaterThanOrEqualTo(120000.00);
        assertThat(grossProfit).isCloseTo(rev - cogs, org.assertj.core.data.Offset.offset(0.01));
        assertThat(exp).isGreaterThanOrEqualTo(8000.00);
        assertThat(netProfit).isCloseTo(grossProfit - exp, org.assertj.core.data.Offset.offset(0.01));
        assertThat(pnl.get("expenseBreakdown").isArray()).isTrue();
        assertThat(pnl.get("expenseBreakdown").size()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @Order(5)
    void testStockValuationReport() throws Exception {
        String res = mockMvc.perform(get("/api/v1/reports/inventory-valuation")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("warehouseId", warehouseId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode val = objectMapper.readTree(res);
        // After selling 2 TVs: 3 TVs left (3 * 60,000 = 180,000 cost, 3 * 85,000 = 255,000 retail)
        // 4 Sofas left (4 * 45,000 = 180,000 cost, 4 * 70,000 = 280,000 retail)
        // Total cost value = 360,000 DZD, Total retail value = 535,000 DZD
        assertThat(val.get("totalSkus").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(val.get("totalAvailableUnits").asLong()).isGreaterThanOrEqualTo(7);
        assertThat(val.get("totalCostValue").asDouble()).isGreaterThanOrEqualTo(360000.00);
        assertThat(val.get("totalRetailValue").asDouble()).isGreaterThanOrEqualTo(535000.00);
        assertThat(val.get("potentialProfit").asDouble()).isGreaterThanOrEqualTo(175000.00);
        assertThat(val.get("items").isArray()).isTrue();
    }

    @Test
    @Order(6)
    void testCustomerAgingReport() throws Exception {
        String res = mockMvc.perform(get("/api/v1/reports/customer-aging")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode aging = objectMapper.readTree(res);
        assertThat(aging.get("totalCustomersWithDebt").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(aging.get("totalOutstandingDebt").asDouble()).isGreaterThanOrEqualTo(70000.00);
        assertThat(aging.get("customers").isArray()).isTrue();
    }

    @Test
    @Order(7)
    void testTopSellingProductsReport() throws Exception {
        String res = mockMvc.perform(get("/api/v1/reports/top-selling")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode top = objectMapper.readTree(res);
        assertThat(top.isArray()).isTrue();
        assertThat(top.size()).isGreaterThanOrEqualTo(1);
        JsonNode tvItem = null;
        for (JsonNode item : top) {
            if (item.get("sku").asText().equals(TV_SKU)) {
                tvItem = item;
                break;
            }
        }
        assertThat(tvItem).isNotNull();
        java.util.Objects.requireNonNull(tvItem);
        assertThat(tvItem.get("quantitySold").asLong()).isEqualTo(2);
        assertThat(tvItem.get("totalRevenue").asDouble()).isEqualTo(170000.00);
        assertThat(tvItem.get("totalCost").asDouble()).isEqualTo(120000.00);
        assertThat(tvItem.get("totalProfit").asDouble()).isEqualTo(50000.00);
    }

    @Test
    @Order(8)
    void testExecutiveDashboardSummary() throws Exception {
        String res = mockMvc.perform(get("/api/v1/reports/dashboard")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode dash = objectMapper.readTree(res);
        double rev = dash.get("todaySalesTotal").asDouble();
        double cogs = dash.get("costOfGoodsSold").asDouble();
        double grossProfit = dash.get("grossProfit").asDouble();
        double exp = dash.get("totalExpenses").asDouble();
        double netProfit = dash.get("netProfit").asDouble();

        assertThat(rev).isGreaterThanOrEqualTo(170000.00);
        assertThat(cogs).isGreaterThanOrEqualTo(120000.00);
        assertThat(grossProfit).isCloseTo(rev - cogs, org.assertj.core.data.Offset.offset(0.01));
        assertThat(exp).isGreaterThanOrEqualTo(8000.00);
        assertThat(netProfit).isCloseTo(grossProfit - exp, org.assertj.core.data.Offset.offset(0.01));
        assertThat(dash.get("stockValuationCost").asDouble()).isGreaterThanOrEqualTo(360000.00);
        assertThat(dash.get("totalCustomerReceivables").asDouble()).isGreaterThanOrEqualTo(70000.00);
    }
}
