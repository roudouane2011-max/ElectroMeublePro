package com.electrofurniture.retail.cash.entity;

import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cash_transactions")
@Getter @Setter @NoArgsConstructor
public class CashTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "register_id", nullable = false)
    @JsonIgnore
    private CashRegister register;

    @Column(name = "register_id", insertable = false, updatable = false)
    private UUID registerId;

    @Column(name = "transaction_type", nullable = false, length = 30)
    private String transactionType; // OPENING, SALE_CASH, PAYMENT_IN, EXPENSE, WITHDRAWAL, DEPOSIT, ADJUSTMENT

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    @Column(name = "reference_id")
    private UUID referenceId;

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
