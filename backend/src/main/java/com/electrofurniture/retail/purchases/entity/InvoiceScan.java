package com.electrofurniture.retail.purchases.entity;

import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoice_scans")
@Getter @Setter @NoArgsConstructor
public class InvoiceScan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    @JsonIgnore
    private Supplier supplier;

    @Column(name = "supplier_id", insertable = false, updatable = false)
    private UUID supplierId;

    public String getSupplierName() {
        return supplier != null ? supplier.getName() : null;
    }

    @Column(name = "file_url", nullable = false, columnDefinition = "TEXT")
    private String fileUrl;

    @Column(name = "image_sha256", nullable = false, length = 64, unique = true)
    private String imageSha256;

    @Column(nullable = false, length = 20)
    private String status = "UPLOADED"; // UPLOADED, EXTRACTING, NEEDS_REVIEW, CONVERTED_TO_DRAFT, FAILED, DISCARDED

    @Column(name = "raw_ai_json", columnDefinition = "TEXT")
    private String rawAiJson;

    @Column(length = 200)
    private String model;

    @Column(name = "confidence_summary", precision = 5, scale = 4)
    private BigDecimal confidenceSummary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "converted_purchase_id")
    @JsonIgnore
    private Purchase convertedPurchase;

    @Column(name = "converted_purchase_id", insertable = false, updatable = false)
    private UUID convertedPurchaseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    public String getCreatedByUsername() {
        return createdBy != null ? createdBy.getUsername() : null;
    }

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "invoiceScan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceScanCorrection> corrections = new ArrayList<>();
}
