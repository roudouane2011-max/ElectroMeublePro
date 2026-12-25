package com.electrofurniture.retail.reports.service;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.expenses.repository.ExpenseRepository;
import com.electrofurniture.retail.installments.entity.Installment;
import com.electrofurniture.retail.installments.repository.InstallmentRepository;
import com.electrofurniture.retail.inventory.entity.StockBalance;
import com.electrofurniture.retail.inventory.repository.StockBalanceRepository;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.reports.dto.ReportDtos.*;
import com.electrofurniture.retail.sales.repository.SaleItemRepository;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ExpenseRepository expenseRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final InstallmentRepository installmentRepository;

    @PreAuthorize("hasAnyAuthority('REPORT_SALES', 'REPORT_PROFIT')")
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(UUID storeId) {
        LocalDate today = LocalDate.now();
        Instant startOfToday = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endOfToday = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);

        long todaySalesCount = saleRepository.countConfirmedSalesBetween(storeId, startOfToday, endOfToday);
        BigDecimal todaySalesTotal = saleRepository.sumConfirmedSalesBetween(storeId, startOfToday, endOfToday);

        LocalDate startOfMonth = today.withDayOfMonth(1);
        Instant startOfMonthInstant = startOfMonth.atStartOfDay(ZoneOffset.UTC).toInstant();

        long periodSalesCount = saleRepository.countConfirmedSalesBetween(storeId, startOfMonthInstant, endOfToday);
        BigDecimal periodSalesTotal = saleRepository.sumConfirmedSalesBetween(storeId, startOfMonthInstant, endOfToday);

        BigDecimal cogs = saleItemRepository.sumCostOfGoodsSoldBetween(storeId, startOfMonthInstant, endOfToday);
        BigDecimal grossProfit = periodSalesTotal.subtract(cogs);
        BigDecimal grossMarginPct = calculatePercentage(grossProfit, periodSalesTotal);

        BigDecimal totalExpenses = expenseRepository.sumExpensesBetween(storeId, startOfMonth, today);
        BigDecimal netProfit = grossProfit.subtract(totalExpenses);
        BigDecimal netMarginPct = calculatePercentage(netProfit, periodSalesTotal);

        // Stock valuation
        List<StockBalance> balances = stockBalanceRepository.findStockBalancesForValuation(storeId, null);
        BigDecimal stockValuationCost = BigDecimal.ZERO;
        BigDecimal stockValuationRetail = BigDecimal.ZERO;
        for (StockBalance sb : balances) {
            Product p = sb.getProduct();
            if (p != null && sb.getQuantityAvailable() > 0) {
                BigDecimal qty = BigDecimal.valueOf(sb.getQuantityAvailable());
                BigDecimal cost = p.getPurchasePrice() != null ? p.getPurchasePrice() : BigDecimal.ZERO;
                BigDecimal retail = p.getRetailPrice() != null ? p.getRetailPrice() : BigDecimal.ZERO;
                stockValuationCost = stockValuationCost.add(cost.multiply(qty));
                stockValuationRetail = stockValuationRetail.add(retail.multiply(qty));
            }
        }
        BigDecimal potentialStockMargin = stockValuationRetail.subtract(stockValuationCost);

        // Receivables & Payables
        BigDecimal totalReceivables = customerRepository.sumReceivables(storeId);
        long overdueCount = installmentRepository.countOverdueInstallments(storeId, today);
        BigDecimal overdueAmount = installmentRepository.sumOverdueAmount(storeId, today);
        BigDecimal totalPayables = supplierRepository.sumPayables(storeId);

        long lowStockCount = stockBalanceRepository.findLowStock(storeId, 5).size();

        return DashboardSummaryResponse.builder()
                .todaySalesCount(todaySalesCount)
                .todaySalesTotal(todaySalesTotal)
                .periodSalesCount(periodSalesCount)
                .periodSalesTotal(periodSalesTotal)
                .costOfGoodsSold(cogs)
                .grossProfit(grossProfit)
                .grossMarginPercentage(grossMarginPct)
                .totalExpenses(totalExpenses)
                .netProfit(netProfit)
                .netMarginPercentage(netMarginPct)
                .stockValuationCost(stockValuationCost)
                .stockValuationRetail(stockValuationRetail)
                .potentialStockMargin(potentialStockMargin)
                .totalCustomerReceivables(totalReceivables)
                .overdueInstallmentsCount(overdueCount)
                .overdueInstallmentsAmount(overdueAmount)
                .totalSupplierPayables(totalPayables)
                .lowStockItemsCount(lowStockCount)
                .build();
    }

    @PreAuthorize("hasAuthority('REPORT_PROFIT')")
    @Transactional(readOnly = true)
    public ProfitLossResponse getProfitLoss(UUID storeId, LocalDate startDate, LocalDate endDate) {
        long totalSalesCount;
        BigDecimal totalRevenue;
        BigDecimal cogs;
        BigDecimal totalExpenses;
        List<Object[]> rawCategories;

        if (startDate != null && endDate != null) {
            Instant startInstant = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant endInstant = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);

            totalSalesCount = saleRepository.countConfirmedSalesBetween(storeId, startInstant, endInstant);
            totalRevenue = saleRepository.sumConfirmedSalesBetween(storeId, startInstant, endInstant);
            cogs = saleItemRepository.sumCostOfGoodsSoldBetween(storeId, startInstant, endInstant);
            totalExpenses = expenseRepository.sumExpensesBetween(storeId, startDate, endDate);
            rawCategories = expenseRepository.sumExpensesByCategoryBetween(storeId, startDate, endDate);
        } else {
            totalSalesCount = saleRepository.countAllConfirmedSales(storeId);
            totalRevenue = saleRepository.sumAllConfirmedSales(storeId);
            cogs = saleItemRepository.sumAllCostOfGoodsSold(storeId);
            totalExpenses = expenseRepository.sumAllExpenses(storeId);
            rawCategories = expenseRepository.sumAllExpensesByCategory(storeId);
        }

        BigDecimal grossProfit = totalRevenue.subtract(cogs);
        BigDecimal grossMarginPct = calculatePercentage(grossProfit, totalRevenue);

        BigDecimal netProfit = grossProfit.subtract(totalExpenses);
        BigDecimal netMarginPct = calculatePercentage(netProfit, totalRevenue);

        List<ExpenseCategoryBreakdown> breakdowns = new ArrayList<>();
        for (Object[] row : rawCategories) {
            String catName = (String) row[0];
            BigDecimal amount = (BigDecimal) row[1];
            BigDecimal pct = calculatePercentage(amount, totalExpenses);
            breakdowns.add(ExpenseCategoryBreakdown.builder()
                    .categoryName(catName)
                    .amount(amount)
                    .percentage(pct)
                    .build());
        }

        return ProfitLossResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalSalesCount(totalSalesCount)
                .totalRevenue(totalRevenue)
                .costOfGoodsSold(cogs)
                .grossProfit(grossProfit)
                .grossMarginPercentage(grossMarginPct)
                .totalExpenses(totalExpenses)
                .netProfit(netProfit)
                .netMarginPercentage(netMarginPct)
                .expenseBreakdown(breakdowns)
                .build();
    }

    @PreAuthorize("hasAuthority('REPORT_STOCK')")
    @Transactional(readOnly = true)
    public StockValuationResponse getStockValuation(UUID storeId, UUID warehouseId) {
        List<StockBalance> balances = stockBalanceRepository.findStockBalancesForValuation(storeId, warehouseId);

        Set<UUID> uniqueProductIds = new HashSet<>();
        long totalPhysical = 0;
        long totalAvailable = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalRetail = BigDecimal.ZERO;

        List<StockValuationItemResponse> items = new ArrayList<>();
        String warehouseName = null;

        for (StockBalance sb : balances) {
            Product p = sb.getProduct();
            if (p == null) continue;

            if (warehouseName == null && sb.getWarehouse() != null) {
                warehouseName = sb.getWarehouse().getName();
            }

            uniqueProductIds.add(p.getId());
            totalPhysical += sb.getQuantityPhysical();
            totalAvailable += sb.getQuantityAvailable();

            BigDecimal costPrice = p.getPurchasePrice() != null ? p.getPurchasePrice() : BigDecimal.ZERO;
            BigDecimal retailPrice = p.getRetailPrice() != null ? p.getRetailPrice() : BigDecimal.ZERO;
            BigDecimal qtyAvail = BigDecimal.valueOf(Math.max(0, sb.getQuantityAvailable()));

            BigDecimal lineCost = costPrice.multiply(qtyAvail);
            BigDecimal lineRetail = retailPrice.multiply(qtyAvail);
            BigDecimal lineMargin = lineRetail.subtract(lineCost);

            totalCost = totalCost.add(lineCost);
            totalRetail = totalRetail.add(lineRetail);

            String catName = p.getCategory() != null ? p.getCategory().getNameAr() : null;

            items.add(StockValuationItemResponse.builder()
                    .productId(p.getId())
                    .sku(p.getSku())
                    .nameAr(p.getNameAr())
                    .nameFr(p.getNameFr())
                    .categoryName(catName)
                    .warehouseName(sb.getWarehouse() != null ? sb.getWarehouse().getName() : null)
                    .physicalQuantity(sb.getQuantityPhysical())
                    .availableQuantity(sb.getQuantityAvailable())
                    .unitCost(costPrice)
                    .unitRetail(retailPrice)
                    .totalCost(lineCost)
                    .totalRetail(lineRetail)
                    .potentialMargin(lineMargin)
                    .build());
        }

        BigDecimal potentialProfit = totalRetail.subtract(totalCost);
        BigDecimal potentialMarginPct = calculatePercentage(potentialProfit, totalRetail);

        return StockValuationResponse.builder()
                .warehouseId(warehouseId)
                .warehouseName(warehouseId != null ? warehouseName : "All Warehouses")
                .totalSkus(uniqueProductIds.size())
                .totalPhysicalUnits(totalPhysical)
                .totalAvailableUnits(totalAvailable)
                .totalCostValue(totalCost)
                .totalRetailValue(totalRetail)
                .potentialProfit(potentialProfit)
                .potentialMarginPercentage(potentialMarginPct)
                .items(items)
                .build();
    }

    @PreAuthorize("hasAuthority('REPORT_CUSTOMERS')")
    @Transactional(readOnly = true)
    public CustomerAgingResponse getCustomerAging(UUID storeId) {
        List<Customer> customersWithDebt = customerRepository.findCustomersWithDebt(storeId);
        LocalDate today = LocalDate.now();

        BigDecimal totalDebt = BigDecimal.ZERO;
        BigDecimal currentBucket = BigDecimal.ZERO;
        BigDecimal bucket31To60 = BigDecimal.ZERO;
        BigDecimal bucket61To90 = BigDecimal.ZERO;
        BigDecimal bucket90Plus = BigDecimal.ZERO;

        List<CustomerAgingItemResponse> customerList = new ArrayList<>();

        for (Customer c : customersWithDebt) {
            BigDecimal cDebt = c.getCreditBalance();
            totalDebt = totalDebt.add(cDebt);

            List<Installment> unpaidInstallments = installmentRepository.findUnpaidInstallmentsByCustomer(c.getId());

            BigDecimal cCurrent = BigDecimal.ZERO;
            BigDecimal c31To60 = BigDecimal.ZERO;
            BigDecimal c61To90 = BigDecimal.ZERO;
            BigDecimal c90Plus = BigDecimal.ZERO;
            LocalDate oldestDueDate = null;

            BigDecimal accountedInstallmentDebt = BigDecimal.ZERO;

            for (Installment inst : unpaidInstallments) {
                BigDecimal remaining = inst.getAmountDue().subtract(inst.getAmountPaid());
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) continue;

                accountedInstallmentDebt = accountedInstallmentDebt.add(remaining);

                if (oldestDueDate == null || (inst.getDueDate() != null && inst.getDueDate().isBefore(oldestDueDate))) {
                    oldestDueDate = inst.getDueDate();
                }

                if (inst.getDueDate() == null || !inst.getDueDate().isBefore(today)) {
                    // Not overdue yet or due today
                    cCurrent = cCurrent.add(remaining);
                } else {
                    long daysOverdue = ChronoUnit.DAYS.between(inst.getDueDate(), today);
                    if (daysOverdue <= 30) {
                        cCurrent = cCurrent.add(remaining);
                    } else if (daysOverdue <= 60) {
                        c31To60 = c31To60.add(remaining);
                    } else if (daysOverdue <= 90) {
                        c61To90 = c61To90.add(remaining);
                    } else {
                        c90Plus = c90Plus.add(remaining);
                    }
                }
            }

            // If customer has debt not tied to installments, attribute to current bucket
            BigDecimal nonInstallmentDebt = cDebt.subtract(accountedInstallmentDebt);
            if (nonInstallmentDebt.compareTo(BigDecimal.ZERO) > 0) {
                cCurrent = cCurrent.add(nonInstallmentDebt);
            }

            currentBucket = currentBucket.add(cCurrent);
            bucket31To60 = bucket31To60.add(c31To60);
            bucket61To90 = bucket61To90.add(c61To90);
            bucket90Plus = bucket90Plus.add(c90Plus);

            customerList.add(CustomerAgingItemResponse.builder()
                    .customerId(c.getId())
                    .customerName(c.getName())
                    .phone(c.getPhone1())
                    .creditLimit(c.getCreditLimit())
                    .totalDebt(cDebt)
                    .currentDebt(cCurrent)
                    .debt31To60(c31To60)
                    .debt61To90(c61To90)
                    .debt90Plus(c90Plus)
                    .oldestDueDate(oldestDueDate)
                    .build());
        }

        return CustomerAgingResponse.builder()
                .totalCustomersWithDebt(customersWithDebt.size())
                .totalOutstandingDebt(totalDebt)
                .currentDebt(currentBucket)
                .debt31To60(bucket31To60)
                .debt61To90(bucket61To90)
                .debt90Plus(bucket90Plus)
                .customers(customerList)
                .build();
    }

    @PreAuthorize("hasAuthority('REPORT_SALES')")
    @Transactional(readOnly = true)
    public List<TopSellingProductResponse> getTopSellingProducts(
            UUID storeId, LocalDate startDate, LocalDate endDate, int limit) {
        PageRequest pageRequest = PageRequest.of(0, Math.max(1, limit));
        List<Object[]> rows;
        if (startDate != null && endDate != null) {
            Instant startInstant = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant endInstant = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
            rows = saleItemRepository.findTopSellingProductsBetween(storeId, startInstant, endInstant, pageRequest);
        } else {
            rows = saleItemRepository.findAllTopSellingProducts(storeId, pageRequest);
        }

        List<TopSellingProductResponse> results = new ArrayList<>();
        for (Object[] r : rows) {
            UUID prodId = (UUID) r[0];
            String sku = (String) r[1];
            String nameAr = (String) r[2];
            String nameFr = (String) r[3];
            String catName = (String) r[4];
            long qty = ((Number) r[5]).longValue();
            BigDecimal rev = (BigDecimal) r[6];
            BigDecimal cost = (BigDecimal) r[7];
            BigDecimal profit = rev.subtract(cost);
            BigDecimal marginPct = calculatePercentage(profit, rev);

            results.add(TopSellingProductResponse.builder()
                    .productId(prodId)
                    .sku(sku)
                    .nameAr(nameAr)
                    .nameFr(nameFr)
                    .categoryName(catName)
                    .quantitySold(qty)
                    .totalRevenue(rev)
                    .totalCost(cost)
                    .totalProfit(profit)
                    .marginPercentage(marginPct)
                    .build());
        }
        return results;
    }

    private BigDecimal calculatePercentage(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return numerator.multiply(BigDecimal.valueOf(100)).divide(denominator, 2, RoundingMode.HALF_UP);
    }

    @PreAuthorize("hasAuthority('REPORT_SALES')")
    @Transactional(readOnly = true)
    public java.util.List<com.electrofurniture.retail.reports.dto.DailySalesPoint> getSalesTrend(UUID storeId, int days) {
        java.util.List<com.electrofurniture.retail.reports.dto.DailySalesPoint> result = new java.util.ArrayList<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        int safeDays = Math.max(1, Math.min(days, 30));
        for (int i = safeDays - 1; i >= 0; i--) {
            java.time.LocalDate d = today.minusDays(i);
            Instant start = d.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant end = d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
            long count = saleRepository.countConfirmedSalesBetween(storeId, start, end);
            BigDecimal total = saleRepository.sumConfirmedSalesBetween(storeId, start, end);
            result.add(com.electrofurniture.retail.reports.dto.DailySalesPoint.builder()
                    .date(d).count(count).total(total).build());
        }
        return result;
    }

    @PreAuthorize("hasAuthority('REPORT_PROFIT') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public ZakatResponse getZakatSummary(UUID storeId, java.math.BigDecimal goldPricePerGram) {
        if (goldPricePerGram == null || goldPricePerGram.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            goldPricePerGram = java.math.BigDecimal.ZERO;
        }

        // 1. Stock at cost
        java.util.List<StockBalance> balances = stockBalanceRepository.findStockBalancesForValuation(storeId, null);
        java.math.BigDecimal stockCost = java.math.BigDecimal.ZERO;
        for (StockBalance sb : balances) {
            if (sb.getProduct() != null && sb.getQuantityAvailable() > 0) {
                java.math.BigDecimal qty = java.math.BigDecimal.valueOf(sb.getQuantityAvailable());
                java.math.BigDecimal cost = sb.getProduct().getPurchasePrice() != null
                        ? sb.getProduct().getPurchasePrice() : java.math.BigDecimal.ZERO;
                stockCost = stockCost.add(cost.multiply(qty));
            }
        }

        // 2. Customer receivables
        java.math.BigDecimal receivables = customerRepository.sumReceivables(storeId);
        if (receivables == null) receivables = java.math.BigDecimal.ZERO;

        // 3. Supplier payables
        java.math.BigDecimal payables = supplierRepository.sumPayables(storeId);
        if (payables == null) payables = java.math.BigDecimal.ZERO;

        // 4. Net zakat base
        java.math.BigDecimal netBase = stockCost.add(receivables).subtract(payables);
        if (netBase.compareTo(java.math.BigDecimal.ZERO) < 0) netBase = java.math.BigDecimal.ZERO;

        // 5. Nisab = 85 g × gold price per gram
        java.math.BigDecimal nisab = goldPricePerGram.multiply(new java.math.BigDecimal("85"));
        boolean reached = nisab.compareTo(java.math.BigDecimal.ZERO) > 0
                && netBase.compareTo(nisab) >= 0;

        // 6. Zakat = 2.5%
        java.math.BigDecimal rate = new java.math.BigDecimal("0.025");
        java.math.BigDecimal zakat = reached
                ? netBase.multiply(rate).setScale(2, RoundingMode.HALF_UP)
                : java.math.BigDecimal.ZERO;

        return ZakatResponse.builder()
                .asOfDate(java.time.LocalDate.now())
                .stockCostValue(stockCost)
                .customerReceivables(receivables)
                .supplierPayables(payables)
                .netZakatBase(netBase)
                .goldPricePerGram(goldPricePerGram)
                .nisabThreshold(nisab)
                .nisabReached(reached)
                .zakatRate(rate)
                .zakatDue(zakat)
                .build();
    }
}