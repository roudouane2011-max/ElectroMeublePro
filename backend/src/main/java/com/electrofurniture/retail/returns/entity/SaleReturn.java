package com.electrofurniture.retail.returns.entity;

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
@Table(name = "returns")
@Getter @Setter @NoArgsConstructor
public class SaleReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "sale_id", nullable = false)
    private UUID saleId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "return_number", unique = true, length = 50)
    private String returnNumber;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "condition", nullable = false, length = 30)
    private String condition = "GOOD";

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "refund_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "refund_method", length = 30)
    private String refundMethod;

    @Column(name = "return_date", nullable = false)
    private Instant returnDate = Instant.now();

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "saleReturn", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SaleReturnItem> items = new ArrayList<>();
}