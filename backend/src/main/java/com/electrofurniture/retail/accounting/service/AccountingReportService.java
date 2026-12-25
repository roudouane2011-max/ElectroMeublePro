package com.electrofurniture.retail.accounting.service;

import com.electrofurniture.retail.accounting.domain.Account;
import com.electrofurniture.retail.accounting.domain.JournalEntry;
import com.electrofurniture.retail.accounting.domain.JournalEntryLine;
import com.electrofurniture.retail.accounting.repository.AccountRepository;
import com.electrofurniture.retail.accounting.repository.JournalEntryLineRepository;
import com.electrofurniture.retail.accounting.repository.JournalEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class AccountingReportService {

    private final AccountRepository accountRepo;
    private final JournalEntryRepository entryRepo;
    private final JournalEntryLineRepository lineRepo;

    public AccountingReportService(
            AccountRepository accountRepo,
            JournalEntryRepository entryRepo,
            JournalEntryLineRepository lineRepo
    ) {
        this.accountRepo = accountRepo;
        this.entryRepo = entryRepo;
        this.lineRepo = lineRepo;
    }

    public List<Account> getChartOfAccounts() {
        return accountRepo.findByActiveTrueOrderByAccountCodeAsc();
    }

    public List<JournalEntry> getJournalEntries(LocalDate start, LocalDate end) {
        LocalDate s = start != null ? start : LocalDate.now().minusMonths(1);
        LocalDate e = end != null ? end : LocalDate.now();
        return entryRepo.findByEntryDateBetweenOrderByEntryDateDesc(s, e);
    }

    public Map<String, Object> getGrandLivre(String accountCode) {
        Account acc = accountRepo.findByAccountCode(accountCode)
                .orElseThrow(() -> new IllegalArgumentException("الحساب المحاسبي غير موجود: " + accountCode));

        List<JournalEntryLine> lines = lineRepo.findByAccountCodeOrderByJournalEntry_EntryDateAsc(accountCode);

        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;

        List<Map<String, Object>> rows = new ArrayList<>();
        for (JournalEntryLine l : lines) {
            BigDecimal deb = l.getDebitAmount() != null ? l.getDebitAmount() : BigDecimal.ZERO;
            BigDecimal cred = l.getCreditAmount() != null ? l.getCreditAmount() : BigDecimal.ZERO;
            totalDebit = totalDebit.add(deb);
            totalCredit = totalCredit.add(cred);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", l.getId());
            row.put("date", l.getJournalEntry().getEntryDate());
            row.put("entryNumber", l.getJournalEntry().getEntryNumber());
            row.put("description", l.getDescription());
            row.put("debit", deb);
            row.put("credit", cred);
            rows.add(row);
        }

        BigDecimal balance = "DEBIT".equalsIgnoreCase(acc.getNormalBalance())
                ? totalDebit.subtract(totalCredit)
                : totalCredit.subtract(totalDebit);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accountCode", acc.getAccountCode());
        result.put("nameAr", acc.getNameAr());
        result.put("nameFr", acc.getNameFr());
        result.put("normalBalance", acc.getNormalBalance());
        result.put("totalDebit", totalDebit);
        result.put("totalCredit", totalCredit);
        result.put("balance", balance);
        result.put("movements", rows);
        return result;
    }

    public Map<String, Object> getTrialBalance() {
        List<Account> accounts = accountRepo.findByActiveTrueOrderByAccountCodeAsc();
        List<Map<String, Object>> rows = new ArrayList<>();

        BigDecimal sumDebit = BigDecimal.ZERO;
        BigDecimal sumCredit = BigDecimal.ZERO;
        BigDecimal sumSoldeDebit = BigDecimal.ZERO;
        BigDecimal sumSoldeCredit = BigDecimal.ZERO;

        for (Account a : accounts) {
            List<JournalEntryLine> lines = lineRepo.findByAccountCodeOrderByJournalEntry_EntryDateAsc(a.getAccountCode());
            if (lines.isEmpty()) continue;

            BigDecimal deb = BigDecimal.ZERO;
            BigDecimal cred = BigDecimal.ZERO;
            for (JournalEntryLine l : lines) {
                if (l.getDebitAmount() != null) deb = deb.add(l.getDebitAmount());
                if (l.getCreditAmount() != null) cred = cred.add(l.getCreditAmount());
            }

            sumDebit = sumDebit.add(deb);
            sumCredit = sumCredit.add(cred);

            BigDecimal soldeDeb = deb.compareTo(cred) > 0 ? deb.subtract(cred) : BigDecimal.ZERO;
            BigDecimal soldeCred = cred.compareTo(deb) > 0 ? cred.subtract(deb) : BigDecimal.ZERO;

            sumSoldeDebit = sumSoldeDebit.add(soldeDeb);
            sumSoldeCredit = sumSoldeCredit.add(soldeCred);

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("code", a.getAccountCode());
            r.put("nameAr", a.getNameAr());
            r.put("accountClass", a.getAccountClass());
            r.put("totalDebit", deb);
            r.put("totalCredit", cred);
            r.put("soldeDebit", soldeDeb);
            r.put("soldeCredit", soldeCred);
            rows.add(r);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("sumDebit", sumDebit);
        result.put("sumCredit", sumCredit);
        result.put("sumSoldeDebit", sumSoldeDebit);
        result.put("sumSoldeCredit", sumSoldeCredit);
        result.put("isBalanced", sumDebit.compareTo(sumCredit) == 0 && sumSoldeDebit.compareTo(sumSoldeCredit) == 0);
        return result;
    }
}
