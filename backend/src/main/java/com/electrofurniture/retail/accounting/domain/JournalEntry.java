package com.electrofurniture.retail.accounting.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journal_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_number", nullable = false, unique = true, length = 40)
    private String entryNumber;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "fiscal_year_id")
    private Long fiscalYearId;

    @Column(name = "period_id")
    private Long periodId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "entry_type", nullable = false, length = 30)
    private String entryType; // SALE, INSTALLMENT_SALE, INSTALLMENT_PAYMENT, PURCHASE, EXPENSE, RETURN, MANUAL

    @Column(name = "source_document", length = 50)
    private String sourceDocument;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "total_debit", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalDebit = BigDecimal.ZERO;

    @Column(name = "total_credit", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalCredit = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "POSTED"; // DRAFT, POSTED, REVERSED

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "posted_by")
    private UUID postedBy;

    @Column(name = "posted_at", nullable = false)
    private Instant postedAt;

    @Column(name = "reversed_entry_id")
    private Long reversedEntryId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "journalEntry", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<JournalEntryLine> lines = new ArrayList<>();

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (postedAt == null) postedAt = now;
        if (status == null) status = "POSTED";
        if (totalDebit == null) totalDebit = BigDecimal.ZERO;
        if (totalCredit == null) totalCredit = BigDecimal.ZERO;
    }

    public void addLine(JournalEntryLine line) {
        lines.add(line);
        line.setJournalEntry(this);
        line.setLineNumber(lines.size());
    }
}
