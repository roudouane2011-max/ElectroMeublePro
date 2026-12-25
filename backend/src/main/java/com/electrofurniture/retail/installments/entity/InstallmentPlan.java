package com.electrofurniture.retail.installments.entity;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.sales.entity.Sale;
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
@Table(name = "installment_plans")
@Getter @Setter @NoArgsConstructor
public class InstallmentPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    @JsonIgnore
    private Sale sale;

    @Column(name = "sale_id", insertable = false, updatable = false)
    private UUID saleId;

    public String getInvoiceNumber() {
        return sale != null ? sale.getInvoiceNumber() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    @JsonIgnore
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private UUID customerId;

    public String getCustomerName() {
        return customer != null ? customer.getName() : null;
    }    @Column(name = "cash_price", precision = 19, scale = 4)
    private BigDecimal cashPrice;

    @Column(name = "pricing_rule", length = 30)
    private String pricingRule;

    @Column(name = "increase_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal increaseAmount = BigDecimal.ZERO;

    @Column(name = "credit_contract_id")
    private UUID creditContractId;



    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @Column(name = "down_payment", nullable = false, precision = 19, scale = 4)
    private BigDecimal downPayment = BigDecimal.ZERO;

    @Column(name = "remaining_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal remainingAmount;

    @Column(name = "num_installments", nullable = false)
    private int numInstallments;

    @Column(nullable = false, length = 20)
    private String frequency = "MONTHLY"; // WEEKLY, BIWEEKLY, MONTHLY, CUSTOM

    @Column(name = "first_due_date", nullable = false)
    private LocalDate firstDueDate;

    @Column(name = "installment_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal installmentAmount;

    @Column(name = "last_installment_adjustment", nullable = false, precision = 19, scale = 4)
    private BigDecimal lastInstallmentAdjustment = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE"; // ACTIVE, COMPLETED, CANCELLED

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    public String getCreatedByUsername() {
        return createdBy != null ? createdBy.getUsername() : null;
    }

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("installmentNumber ASC")
    private List<Installment> installments = new ArrayList<>();
}
