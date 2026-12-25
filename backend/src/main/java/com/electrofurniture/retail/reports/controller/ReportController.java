package com.electrofurniture.retail.reports.controller;

import com.electrofurniture.retail.reports.dto.ReportDtos.*;
import com.electrofurniture.retail.reports.service.ReportService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports & Analytics", description = "Executive KPI Dashboard, P&L, Inventory Valuation, Customer Aging, and Sales Analytics")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get high-level executive dashboard summary and KPIs")
    public ResponseEntity<DashboardSummaryResponse> getDashboardSummary(
            @AuthenticationPrincipal User user) {
        DashboardSummaryResponse res = reportService.getDashboardSummary(user.getStoreId());
        if (!canViewProfit()) {
            res.setCostOfGoodsSold(null);
            res.setGrossProfit(null);
            res.setGrossMarginPercentage(null);
            res.setNetProfit(null);
            res.setNetMarginPercentage(null);
            res.setStockValuationCost(null);
            res.setPotentialStockMargin(null);
        }
        return ResponseEntity.ok(res);
    }

    @GetMapping("/profit-loss")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('REPORT_PROFIT') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_MANAGER')")
    @Operation(summary = "Get Profit & Loss (P&L) statement with revenue, COGS, and expense breakdown")
    public ResponseEntity<ProfitLossResponse> getProfitLoss(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportService.getProfitLoss(user.getStoreId(), startDate, endDate));
    }

    @GetMapping("/inventory-valuation")
    @Operation(summary = "Get stock valuation at purchase cost vs retail value with potential profit margin")
    public ResponseEntity<StockValuationResponse> getStockValuation(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID warehouseId) {
        return ResponseEntity.ok(reportService.getStockValuation(user.getStoreId(), warehouseId));
    }

    @GetMapping("/customer-aging")
    @Operation(summary = "Get customer receivables aging analysis (0-30, 31-60, 61-90, 90+ days)")
    public ResponseEntity<CustomerAgingResponse> getCustomerAging(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(reportService.getCustomerAging(user.getStoreId()));
    }

    @GetMapping("/top-selling")
    @Operation(summary = "Get top selling products by revenue and profitability")
    public ResponseEntity<List<TopSellingProductResponse>> getTopSellingProducts(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(reportService.getTopSellingProducts(user.getStoreId(), startDate, endDate, limit));
    }

    @GetMapping("/sales-trend")
    @Operation(summary = "Get daily sales totals for the last N days (default 7)")
    public ResponseEntity<java.util.List<com.electrofurniture.retail.reports.dto.DailySalesPoint>> getSalesTrend(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(reportService.getSalesTrend(user.getStoreId(), days));
    }

    @GetMapping("/zakat")
    @Operation(summary = "Compute Zakat base and due (2.5%) for the store")
    public ResponseEntity<ZakatResponse> getZakat(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) BigDecimal goldPricePerGram) {
        BigDecimal price = goldPricePerGram != null ? goldPricePerGram : BigDecimal.ZERO;
        return ResponseEntity.ok(reportService.getZakatSummary(user.getStoreId(), price));
    }

    private boolean canViewProfit() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a ->
                "REPORT_PROFIT".equals(a.getAuthority()) ||
                "ROLE_OWNER".equals(a.getAuthority()) ||
                "ROLE_ADMIN".equals(a.getAuthority()) ||
                "ROLE_MANAGER".equals(a.getAuthority()));
    }
}