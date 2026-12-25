package com.electrofurniture.retail.purchases.entity;

import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "purchase_payments")
@Getter @Setter @NoArgsConstructor
public class PurchasePayment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    @JsonIgnore
    private Purchase purchase;

    @Column(name = "purchase_id", insertable = false, updatable = false)
    private UUID purchaseId;

    @Column(name = "payment_method", nullable = false, length = 30)
    private String paymentMethod; // CASH, CHECK, BANK_TRANSFER, PROMISSORY_NOTE

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(length = 200)
    private String reference;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate = LocalDate.now();

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    public String getCreatedByUsername() {
        return createdBy != null ? createdBy.getUsername() : null;
    }

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();
}
