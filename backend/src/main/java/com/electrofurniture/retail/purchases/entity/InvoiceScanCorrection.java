package com.electrofurniture.retail.purchases.entity;

import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invoice_scan_corrections")
@Getter @Setter @NoArgsConstructor
public class InvoiceScanCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id", nullable = false)
    @JsonIgnore
    private InvoiceScan invoiceScan;

    @Column(name = "scan_id", insertable = false, updatable = false)
    private UUID scanId;

    @Column(name = "field_name", nullable = false, length = 100)
    private String fieldName;

    @Column(name = "ai_value", columnDefinition = "TEXT")
    private String aiValue;

    @Column(name = "final_value", columnDefinition = "TEXT")
    private String finalValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private User user;

    @Column(name = "user_id", insertable = false, updatable = false)
    private UUID userId;

    public String getUsername() {
        return user != null ? user.getUsername() : null;
    }

    @Column(name = "corrected_at", updatable = false)
    private Instant correctedAt = Instant.now();
}
