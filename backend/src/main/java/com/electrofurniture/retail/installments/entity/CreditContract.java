package com.electrofurniture.retail.installments.entity;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "credit_contracts")
@Getter @Setter @NoArgsConstructor
public class CreditContract {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    @JsonIgnore
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    @JsonIgnore
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private UUID customerId;

    public String getCustomerName() {
        return customer != null ? customer.getName() : null;
    }

    public String getCustomerPhone() {
        return customer != null ? customer.getPhone1() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id")
    @JsonIgnore
    private Sale sale;

    @Column(name = "sale_id", insertable = false, updatable = false)
    private UUID saleId;

    public String getInvoiceNumber() {
        return sale != null ? sale.getInvoiceNumber() : null;
    }

    @Column(name = "contract_number", nullable = false, unique = true, length = 50)
    private String contractNumber;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE"; // DRAFT, PENDING_APPROVAL, ACTIVE, PARTIALLY_PAID, OVERDUE, SETTLED_EARLY, COMPLETED, CANCELLED

    @Column(name = "cash_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal cashPrice;

    @Column(name = "pricing_rule", nullable = false, length = 30)
    private String pricingRule = "PERCENTAGE_INCREASE"; // NO_INCREASE, FIXED_INCREASE, PERCENTAGE_INCREASE

    @Column(name = "increase_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal increaseAmount = BigDecimal.ZERO;

    @Column(name = "installment_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal installmentPrice;

    @Column(name = "down_payment", nullable = false, precision = 19, scale = 4)
    private BigDecimal downPayment = BigDecimal.ZERO;

    @Column(name = "financed_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal financedAmount;

    @Column(name = "num_installments", nullable = false)
    private int numInstallments;

    @Column(nullable = false, length = 20)
    private String frequency = "MONTHLY"; // WEEKLY, BIWEEKLY, MONTHLY, CUSTOM

    @Column(name = "first_due_date", nullable = false)
    private LocalDate firstDueDate;

    @Column(name = "installment_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal installmentAmount;

    @Column(name = "remaining_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal remainingBalance;

    @Column(name = "credit_file_completion_pct", nullable = false)
    private int creditFileCompletionPct = 100;

    @Column(name = "grace_period_days", nullable = false)
    private int gracePeriodDays = 3;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    @JsonIgnore
    private User approvedBy;

    public String getApprovedByUsername() {
        return approvedBy != null ? approvedBy.getUsername() : null;
    }

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "override_reason", columnDefinition = "TEXT")
    private String overrideReason;

    @Column(name = "terms_and_conditions", columnDefinition = "TEXT")
    private String termsAndConditions;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    @JsonIgnore
    private User seller;

    public String getSellerName() {
        return seller != null ? seller.getFullName() : null;
    }

    @Column(name = "applied_rate_pct", precision = 5, scale = 2)
    private BigDecimal appliedRatePct;

    @Column(name = "rate_duration_months")
    private Integer rateDurationMonths;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    public String getCreatedByUsername() {
        return createdBy != null ? createdBy.getUsername() : null;
    }

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CreditContractItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CreditGuarantor> guarantors = new ArrayList<>();
}
