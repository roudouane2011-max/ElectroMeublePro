package com.electrofurniture.retail.accounting.service;

import com.electrofurniture.retail.accounting.domain.AccountingPeriod;
import com.electrofurniture.retail.accounting.domain.FiscalYear;
import com.electrofurniture.retail.accounting.domain.JournalEntry;
import com.electrofurniture.retail.accounting.domain.JournalEntryLine;
import com.electrofurniture.retail.accounting.repository.AccountingPeriodRepository;
import com.electrofurniture.retail.accounting.repository.AccountingSettingRepository;
import com.electrofurniture.retail.accounting.repository.FiscalYearRepository;
import com.electrofurniture.retail.accounting.repository.JournalEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Centralized SCF Double-Entry Posting Engine for ElectroMeublePro.
 * Adheres to Algerian Système Comptable Financier (SCF).
 * Automatically links Installment Sales, Down Payments, Periodic Installment Collections,
 * Direct Sales, and Purchases into balanced double-entry journal vouchers.
 */
@Service
@Transactional
public class CentralizedPostingEngine {

    private static final Logger log = LoggerFactory.getLogger(CentralizedPostingEngine.class);

    private final JournalEntryRepository journalRepo;
    private final FiscalYearRepository fiscalYearRepo;
    private final AccountingPeriodRepository periodRepo;
    private final AccountingSettingRepository settingRepo;

    public CentralizedPostingEngine(
            JournalEntryRepository journalRepo,
            FiscalYearRepository fiscalYearRepo,
            AccountingPeriodRepository periodRepo,
            AccountingSettingRepository settingRepo
    ) {
        this.journalRepo = journalRepo;
        this.fiscalYearRepo = fiscalYearRepo;
        this.periodRepo = periodRepo;
        this.settingRepo = settingRepo;
    }

    /**
     * Posts an Installment Sale (عقد بيع بالتقسيط) to Algerian SCF accounts:
     * - Debit: Compte 411200 (زبائن البيع بالتقسيط) for Total Financed Price
     * - Credit: Compte 700100/700200 (مبيعات تجهيزات كهرومنزلية وأثاث) for Base Cash Price
     * - Credit: Compte 768000 (هوامش وأرباح التقسيط المالية) for Installment Margin
     * - If Down Payment > 0:
     *     - Debit: Compte 531100 (الصندوق)
     *     - Credit: Compte 411200 (زبائن البيع بالتقسيط)
     */
    public JournalEntry postInstallmentSale(
            UUID contractId,
            String contractNumber,
            LocalDate contractDate,
            UUID storeId,
            UUID customerId,
            String customerName,
            BigDecimal cashPrice,
            BigDecimal increaseAmount,
            BigDecimal totalInstallmentPrice,
            BigDecimal downPayment,
            UUID userId
    ) {
        if (!isAutoPostEnabled()) {
            log.info("Auto-post disabled by configuration.");
            return null;
        }

        LocalDate date = contractDate != null ? contractDate : LocalDate.now();
        Long fyId = resolveFiscalYear(date);
        Long pId = resolvePeriod(date);

        String entryNum = "JE-CRD-" + System.currentTimeMillis();
        String desc = "إثبات عقد بيع بالتقسيط رقم " + contractNumber + " - العميل: " + (customerName != null ? customerName : "عميل تقسيط");

        JournalEntry entry = JournalEntry.builder()
                .entryNumber(entryNum)
                .entryDate(date)
                .fiscalYearId(fyId)
                .periodId(pId)
                .storeId(storeId)
                .entryType("INSTALLMENT_SALE")
                .sourceDocument(contractNumber)
                .description(desc)
                .status("POSTED")
                .createdBy(userId)
                .postedBy(userId)
                .build();

        // 1. Debit 411200: Full Installment Receivable
        entry.addLine(JournalEntryLine.builder()
                .accountCode("411200")
                .description("استحقاق البيع بالتقسيط - " + customerName)
                .debitAmount(totalInstallmentPrice)
                .creditAmount(BigDecimal.ZERO)
                .customerId(customerId)
                .build());

        // 2. Credit 700100: Principal Goods Value (Base Cash Price)
        entry.addLine(JournalEntryLine.builder()
                .accountCode(getSetting("account.sales.electro", "700100"))
                .description("مبيعات أجهزة وأثاث كهرومنزلي بالتقسيط")
                .debitAmount(BigDecimal.ZERO)
                .creditAmount(cashPrice)
                .customerId(customerId)
                .build());

        // 3. Credit 768000: Finance & Installment Margin (if > 0)
        if (increaseAmount != null && increaseAmount.compareTo(BigDecimal.ZERO) > 0) {
            entry.addLine(JournalEntryLine.builder()
                    .accountCode(getSetting("account.finance.margin", "768000"))
                    .description("هامش وفوائد التقسيط المالي")
                    .debitAmount(BigDecimal.ZERO)
                    .creditAmount(increaseAmount)
                    .customerId(customerId)
                    .build());
        }

        // 4. Down Payment (التسبيق / الدفعة الأولى) if paid at contract creation
        if (downPayment != null && downPayment.compareTo(BigDecimal.ZERO) > 0) {
            entry.addLine(JournalEntryLine.builder()
                    .accountCode(getSetting("account.cash.default", "531100"))
                    .description("تحصيل الدفعة الأولى نقداً - عقد " + contractNumber)
                    .debitAmount(downPayment)
                    .creditAmount(BigDecimal.ZERO)
                    .customerId(customerId)
                    .build());

            entry.addLine(JournalEntryLine.builder()
                    .accountCode("411200")
                    .description("تخفيض رصيد العميل بالدفعة الأولى المستلمة")
                    .debitAmount(BigDecimal.ZERO)
                    .creditAmount(downPayment)
                    .customerId(customerId)
                    .build());
        }

        recalculateTotals(entry);
        validateBalanced(entry);

        journalRepo.save(entry);
        log.info("Successfully posted Installment Sale {} to SCF accounts (Total: {} DZD)", contractNumber, entry.getTotalDebit());
        return entry;
    }

    /**
     * Posts a Monthly Installment Collection (تحصيل قسط دوري):
     * - Debit: Compte 531100 (صندوق نقطة البيع) أو 512000 (البنك)
     * - Credit: Compte 411200 (زبائن البيع بالتقسيط)
     */
    public JournalEntry postInstallmentPayment(
            UUID paymentId,
            String paymentReceiptNumber,
            String contractNumber,
            LocalDate paymentDate,
            UUID storeId,
            UUID customerId,
            String customerName,
            BigDecimal amountPaid,
            String paymentMethod,
            UUID userId
    ) {
        if (!isAutoPostEnabled()) return null;

        LocalDate date = paymentDate != null ? paymentDate : LocalDate.now();
        Long fyId = resolveFiscalYear(date);
        Long pId = resolvePeriod(date);

        String entryNum = "JE-PAY-" + System.currentTimeMillis();
        String desc = "تحصيل قسط شهري رقم " + paymentReceiptNumber + " (عقد " + contractNumber + ") - " + customerName;

        String cashOrBank = "VIREMENT".equalsIgnoreCase(paymentMethod) || "CHEQUE".equalsIgnoreCase(paymentMethod)
                ? getSetting("account.bank.default", "512000")
                : getSetting("account.cash.default", "531100");

        JournalEntry entry = JournalEntry.builder()
                .entryNumber(entryNum)
                .entryDate(date)
                .fiscalYearId(fyId)
                .periodId(pId)
                .storeId(storeId)
                .entryType("INSTALLMENT_PAYMENT")
                .sourceDocument(paymentReceiptNumber)
                .description(desc)
                .status("POSTED")
                .createdBy(userId)
                .postedBy(userId)
                .build();

        // Debit: Cash or Bank
        entry.addLine(JournalEntryLine.builder()
                .accountCode(cashOrBank)
                .description("استلام قسط شهري - " + paymentMethod)
                .debitAmount(amountPaid)
                .creditAmount(BigDecimal.ZERO)
                .customerId(customerId)
                .build());

        // Credit: Customer Installment Account 411200
        entry.addLine(JournalEntryLine.builder()
                .accountCode("411200")
                .description("سداد قسط العميل - " + customerName)
                .debitAmount(BigDecimal.ZERO)
                .creditAmount(amountPaid)
                .customerId(customerId)
                .build());

        recalculateTotals(entry);
        validateBalanced(entry);

        journalRepo.save(entry);
        log.info("Successfully posted Installment Payment {} (Amount: {} DZD)", paymentReceiptNumber, amountPaid);
        return entry;
    }

    /**
     * Posts a Direct Retail Sale (فاتورة بيع مباشر):
     * - Debit: Compte 531100 (Caisse) or 411100 (Client Comptant)
     * - Credit: Compte 700100/700200 (Ventes)
     * - Credit: Compte 445700 (TVA collectée) if tax applied
     */
    public JournalEntry postDirectSale(
            UUID saleId,
            String invoiceNumber,
            LocalDate saleDate,
            UUID storeId,
            UUID customerId,
            String customerName,
            BigDecimal totalAmount,
            BigDecimal taxAmount,
            BigDecimal netAmount,
            UUID userId
    ) {
        if (!isAutoPostEnabled()) return null;

        LocalDate date = saleDate != null ? saleDate : LocalDate.now();
        Long fyId = resolveFiscalYear(date);
        Long pId = resolvePeriod(date);

        String entryNum = "JE-SAL-" + System.currentTimeMillis();
        String desc = "فاتورة بيع نقدي ومباشر رقم " + invoiceNumber + " - " + (customerName != null ? customerName : "عميل نقدي");

        JournalEntry entry = JournalEntry.builder()
                .entryNumber(entryNum)
                .entryDate(date)
                .fiscalYearId(fyId)
                .periodId(pId)
                .storeId(storeId)
                .entryType("SALE")
                .sourceDocument(invoiceNumber)
                .description(desc)
                .status("POSTED")
                .createdBy(userId)
                .postedBy(userId)
                .build();

        // Debit Cash / Receivable
        entry.addLine(JournalEntryLine.builder()
                .accountCode(getSetting("account.cash.default", "531100"))
                .description("تحصيل مبيعات نقدية - فاتورة " + invoiceNumber)
                .debitAmount(totalAmount)
                .creditAmount(BigDecimal.ZERO)
                .customerId(customerId)
                .build());

        // Credit Sales 700100
        BigDecimal saleCredit = taxAmount != null && taxAmount.compareTo(BigDecimal.ZERO) > 0 ? netAmount : totalAmount;
        entry.addLine(JournalEntryLine.builder()
                .accountCode(getSetting("account.sales.electro", "700100"))
                .description("إيراد مبيعات أجهزة كهرومنزلية وأثاث")
                .debitAmount(BigDecimal.ZERO)
                .creditAmount(saleCredit)
                .customerId(customerId)
                .build());

        // Credit TVA 445700 if present
        if (taxAmount != null && taxAmount.compareTo(BigDecimal.ZERO) > 0) {
            entry.addLine(JournalEntryLine.builder()
                    .accountCode(getSetting("account.vat.collected", "445700"))
                    .description("الرسم على القيمة المضافة المحصل")
                    .debitAmount(BigDecimal.ZERO)
                    .creditAmount(taxAmount)
                    .customerId(customerId)
                    .build());
        }

        recalculateTotals(entry);
        validateBalanced(entry);

        journalRepo.save(entry);
        log.info("Successfully posted Direct Sale {} to SCF (Amount: {} DZD)", invoiceNumber, totalAmount);
        return entry;
    }

    /**
     * Posts a Purchase from Supplier (فاتورة مشتريات وتوريد بضائع):
     * - Debit: Compte 380000 (مشتريات بضائع مخزنة وسيط)
     * - Credit: Compte 401000 (الموردون)
     */
    public JournalEntry postPurchase(
            UUID purchaseId,
            String purchaseNumber,
            LocalDate purchaseDate,
            UUID storeId,
            UUID supplierId,
            String supplierName,
            BigDecimal totalAmount,
            UUID userId
    ) {
        if (!isAutoPostEnabled()) return null;

        LocalDate date = purchaseDate != null ? purchaseDate : LocalDate.now();
        Long fyId = resolveFiscalYear(date);
        Long pId = resolvePeriod(date);

        String entryNum = "JE-PUR-" + System.currentTimeMillis();
        String desc = "فاتورة شراء بضائع رقم " + purchaseNumber + " - المورد: " + (supplierName != null ? supplierName : "مورد");

        JournalEntry entry = JournalEntry.builder()
                .entryNumber(entryNum)
                .entryDate(date)
                .fiscalYearId(fyId)
                .periodId(pId)
                .storeId(storeId)
                .entryType("PURCHASE")
                .sourceDocument(purchaseNumber)
                .description(desc)
                .status("POSTED")
                .createdBy(userId)
                .postedBy(userId)
                .build();

        // Debit Purchases 380000
        entry.addLine(JournalEntryLine.builder()
                .accountCode(getSetting("account.purchases.default", "380000"))
                .description("مشتريات بضائع وأجهزة مخزنة")
                .debitAmount(totalAmount)
                .creditAmount(BigDecimal.ZERO)
                .supplierId(supplierId)
                .build());

        // Credit Supplier 401000
        entry.addLine(JournalEntryLine.builder()
                .accountCode(getSetting("account.supplier.default", "401000"))
                .description("استحقاق المورد - " + supplierName)
                .debitAmount(BigDecimal.ZERO)
                .creditAmount(totalAmount)
                .supplierId(supplierId)
                .build());

        recalculateTotals(entry);
        validateBalanced(entry);

        journalRepo.save(entry);
        log.info("Successfully posted Purchase {} to SCF (Amount: {} DZD)", purchaseNumber, totalAmount);
        return entry;
    }

    private void recalculateTotals(JournalEntry entry) {
        BigDecimal deb = BigDecimal.ZERO;
        BigDecimal cred = BigDecimal.ZERO;
        for (JournalEntryLine l : entry.getLines()) {
            if (l.getDebitAmount() != null) deb = deb.add(l.getDebitAmount());
            if (l.getCreditAmount() != null) cred = cred.add(l.getCreditAmount());
        }
        entry.setTotalDebit(deb);
        entry.setTotalCredit(cred);
    }

    private void validateBalanced(JournalEntry entry) {
        if (entry.getTotalDebit().compareTo(entry.getTotalCredit()) != 0) {
            throw new IllegalStateException("القيد المحاسبي غير متوازن! المدين (" + entry.getTotalDebit() + ") != الدائن (" + entry.getTotalCredit() + ")");
        }
    }

    private boolean isAutoPostEnabled() {
        return settingRepo.findByKey("accounting.auto_post")
                .map(s -> "true".equalsIgnoreCase(s.getValue()))
                .orElse(true);
    }

    private String getSetting(String key, String def) {
        return settingRepo.findByKey(key).map(s -> s.getValue()).orElse(def);
    }

    private Long resolveFiscalYear(LocalDate date) {
        return fiscalYearRepo.findFirstByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date)
                .map(FiscalYear::getId)
                .orElse(null);
    }

    private Long resolvePeriod(LocalDate date) {
        return periodRepo.findFirstByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date)
                .map(AccountingPeriod::getId)
                .orElse(null);
    }
}
