package com.electrofurniture.retail.installments.entity;

import com.electrofurniture.retail.stores.entity.Store;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_settings")
@Getter @Setter @NoArgsConstructor
public class CreditSettings {

    @Id
    private UUID storeId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "store_id")
    @JsonIgnore
    private Store store;

    @Column(name = "installments_enabled", nullable = false)
    private boolean installmentsEnabled = true;

    @Column(name = "min_down_payment_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal minDownPaymentPct = new BigDecimal("20.00");

    @Column(name = "default_pricing_rule", nullable = false, length = 30)
    private String defaultPricingRule = "PERCENTAGE_INCREASE";

    @Column(name = "default_increase_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultIncreasePct = new BigDecimal("10.00");

    @Column(name = "default_grace_period_days", nullable = false)
    private int defaultGracePeriodDays = 3;

    @Column(name = "allow_partial_payments", nullable = false)
    private boolean allowPartialPayments = true;

    @Column(name = "allow_early_settlement", nullable = false)
    private boolean allowEarlySettlement = true;

    @Column(name = "require_guarantor_above", nullable = false, precision = 19, scale = 4)
    private BigDecimal requireGuarantorAbove = new BigDecimal("200000.00");

    @Column(name = "require_id_document", nullable = false)
    private boolean requireIdDocument = true;

    @Column(name = "require_income_proof", nullable = false)
    private boolean requireIncomeProof = false;

    @Column(name = "rate_3m", nullable = false, precision = 5, scale = 2)
    private BigDecimal rate3m = new BigDecimal("5.00");

    @Column(name = "rate_6m", nullable = false, precision = 5, scale = 2)
    private BigDecimal rate6m = new BigDecimal("8.00");

    @Column(name = "rate_12m", nullable = false, precision = 5, scale = 2)
    private BigDecimal rate12m = new BigDecimal("15.00");

    @Column(name = "rate_24m", nullable = false, precision = 5, scale = 2)
    private BigDecimal rate24m = new BigDecimal("25.00");

    @Column(name = "calculation_rule", nullable = false, length = 30)
    private String calculationRule = "PROGRESSIVE";

    @Column(name = "reminder_days_before_due", nullable = false)
    private int reminderDaysBeforeDue = 3;

    @Column(name = "ccp_account_number", length = 50)
    private String ccpAccountNumber;

    @Column(name = "ccp_key", length = 10)
    private String ccpKey;

    @Column(name = "ccp_account_holder", length = 150)
    private String ccpAccountHolder;

    @Column(name = "ccp_rip", length = 50)
    private String ccpRip;

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();
}
