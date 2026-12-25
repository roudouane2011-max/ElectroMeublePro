package com.electrofurniture.retail.warranties.entity;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.suppliers.entity.Supplier;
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
@Table(name = "warranty_claims")
@Getter @Setter @NoArgsConstructor
public class WarrantyClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warranty_id", nullable = false)
    @JsonIgnore
    private Warranty warranty;

    @Column(name = "warranty_id", insertable = false, updatable = false)
    private UUID warrantyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    @JsonIgnore
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private UUID customerId;

    public String getCustomerName() {
        return customer != null ? customer.getName() : null;
    }

    @Column(name = "claim_number", length = 50, unique = true)
    private String claimNumber;

    @Column(name = "claim_date", nullable = false)
    private LocalDate claimDate = LocalDate.now();

    @Column(name = "problem_description", nullable = false, columnDefinition = "TEXT")
    private String problemDescription;

    @Column(name = "device_condition", columnDefinition = "TEXT")
    private String deviceCondition;

    @Column(name = "action_taken", columnDefinition = "TEXT")
    private String actionTaken;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    @JsonIgnore
    private Supplier supplier;

    @Column(name = "supplier_id", insertable = false, updatable = false)
    private UUID supplierId; // Authorized manufacturer SAV center (e.g. Condor SAV, LG Service)

    public String getSupplierName() {
        return supplier != null ? supplier.getName() : null;
    }

    @Column(name = "repair_center", length = 200)
    private String repairCenter;

    @Column(name = "repair_cost", precision = 19, scale = 4)
    private BigDecimal repairCost;

    @Column(nullable = false, length = 30)
    private String status = "OPEN"; // OPEN, RECEIVED, IN_REPAIR, WAITING_PART, READY, DELIVERED, REJECTED

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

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
