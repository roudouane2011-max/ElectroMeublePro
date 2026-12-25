package com.electrofurniture.retail.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReportDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DashboardSummaryResponse {
        private long todaySalesCount;
        private BigDecimal todaySalesTotal;
        private long periodSalesCount;
        private BigDecimal periodSalesTotal;
        private BigDecimal costOfGoodsSold;
        private BigDecimal grossProfit;
        private BigDecimal grossMarginPercentage;
        private BigDecimal totalExpenses;
        private BigDecimal netProfit;
        private BigDecimal netMarginPercentage;
        private BigDecimal stockValuationCost;
        private BigDecimal stockValuationRetail;
        private BigDecimal potentialStockMargin;
        private BigDecimal totalCustomerReceivables;
        private long overdueInstallmentsCount;
        private BigDecimal overdueInstallmentsAmount;
        private BigDecimal totalSupplierPayables;
        private long lowStockItemsCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProfitLossResponse {
        private LocalDate startDate;
        private LocalDate endDate;
        private long totalSalesCount;
        private BigDecimal totalRevenue;
        private BigDecimal costOfGoodsSold;
        private BigDecimal grossProfit;
        private BigDecimal grossMarginPercentage;
        private BigDecimal totalExpenses;
        private BigDecimal netProfit;
        private BigDecimal netMarginPercentage;
        @Builder.Default
        private List<ExpenseCategoryBreakdown> expenseBreakdown = new ArrayList<>();
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ExpenseCategoryBreakdown {
        private String categoryName;
        private BigDecimal amount;
        private BigDecimal percentage;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StockValuationResponse {
        private UUID warehouseId;
        private String warehouseName;
        private long totalSkus;
        private long totalPhysicalUnits;
        private long totalAvailableUnits;
        private BigDecimal totalCostValue;
        private BigDecimal totalRetailValue;
        private BigDecimal potentialProfit;
        private BigDecimal potentialMarginPercentage;
        @Builder.Default
        private List<StockValuationItemResponse> items = new ArrayList<>();
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StockValuationItemResponse {
        private UUID productId;
        private String sku;
        private String nameAr;
        private String nameFr;
        private String categoryName;
        private String warehouseName;
        private int physicalQuantity;
        private int availableQuantity;
        private BigDecimal unitCost;
        private BigDecimal unitRetail;
        private BigDecimal totalCost;
        private BigDecimal totalRetail;
        private BigDecimal potentialMargin;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CustomerAgingResponse {
        private long totalCustomersWithDebt;
        private BigDecimal totalOutstandingDebt;
        private BigDecimal currentDebt;
        private BigDecimal debt31To60;
        private BigDecimal debt61To90;
        private BigDecimal debt90Plus;
        @Builder.Default
        private List<CustomerAgingItemResponse> customers = new ArrayList<>();
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CustomerAgingItemResponse {
        private UUID customerId;
        private String customerName;
        private String phone;
        private BigDecimal creditLimit;
        private BigDecimal totalDebt;
        private BigDecimal currentDebt;
        private BigDecimal debt31To60;
        private BigDecimal debt61To90;
        private BigDecimal debt90Plus;
        private LocalDate oldestDueDate;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TopSellingProductResponse {
        private UUID productId;
        private String sku;
        private String nameAr;
        private String nameFr;
        private String categoryName;
        private long quantitySold;
        private BigDecimal totalRevenue;
        private BigDecimal totalCost;
        private BigDecimal totalProfit;
        private BigDecimal marginPercentage;
    }

    @Data
    @Builder
    public static class ZakatResponse {
        private java.time.LocalDate asOfDate;
        private java.math.BigDecimal stockCostValue;
        private java.math.BigDecimal customerReceivables;
        private java.math.BigDecimal supplierPayables;
        private java.math.BigDecimal netZakatBase;
        private java.math.BigDecimal goldPricePerGram;
        private java.math.BigDecimal nisabThreshold;
        private boolean nisabReached;
        private java.math.BigDecimal zakatRate;
        private java.math.BigDecimal zakatDue;
    }
}