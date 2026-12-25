package com.electrofurniture.retail.cash.entity;

import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "cash_registers")
@Getter @Setter @NoArgsConstructor
public class CashRegister {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    @JsonIgnore
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private User user;

    @Column(name = "user_id", insertable = false, updatable = false)
    private UUID userId;

    public String getUsername() {
        return user != null ? user.getUsername() : null;
    }

    @Column(name = "open_date", nullable = false)
    private LocalDate openDate = LocalDate.now();

    @Column(name = "close_date")
    private LocalDate closeDate;

    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "expected_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal expectedBalance = BigDecimal.ZERO;

    @Column(name = "actual_balance", precision = 19, scale = 4)
    private BigDecimal actualBalance;

    @Column(precision = 19, scale = 4)
    private BigDecimal difference;

    @Column(nullable = false, length = 20)
    private String status = "OPEN"; // OPEN, CLOSED

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opened_by")
    @JsonIgnore
    private User openedBy;

    public String getOpenedByUsername() {
        return openedBy != null ? openedBy.getUsername() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by")
    @JsonIgnore
    private User closedBy;

    public String getClosedByUsername() {
        return closedBy != null ? closedBy.getUsername() : null;
    }
}
