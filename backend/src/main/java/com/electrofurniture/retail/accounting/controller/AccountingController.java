package com.electrofurniture.retail.accounting.controller;

import com.electrofurniture.retail.accounting.domain.Account;
import com.electrofurniture.retail.accounting.domain.JournalEntry;
import com.electrofurniture.retail.accounting.service.AccountingReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/accounting", "/api/accounting"})
public class AccountingController {

    private final AccountingReportService reportService;

    public AccountingController(AccountingReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/accounts")
    public List<Account> getAccounts() {
        return reportService.getChartOfAccounts();
    }

    @GetMapping("/journal-entries")
    public List<JournalEntry> getJournalEntries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end
    ) {
        return reportService.getJournalEntries(start, end);
    }

    @GetMapping("/grand-livre/{accountCode}")
    public Map<String, Object> getGrandLivre(@PathVariable String accountCode) {
        return reportService.getGrandLivre(accountCode);
    }

    @GetMapping("/trial-balance")
    public Map<String, Object> getTrialBalance() {
        return reportService.getTrialBalance();
    }
}
