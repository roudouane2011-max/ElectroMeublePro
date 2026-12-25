package com.electrofurniture.retail.installments.dto;

import com.electrofurniture.retail.installments.dto.InstallmentDtos.InstallmentResponse;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class CreditContractDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateCreditContractRequest {
        private UUID customerId;
        private UUID saleId;
        private BigDecimal cashPrice;
        private String pricingRule; // NO_INCREASE, FIXED_INCREASE, PERCENTAGE_INCREASE
        private BigDecimal increaseAmount;
        private BigDecimal downPayment;
        private int numInstallments;
        private String frequency; // WEEKLY, BIWEEKLY, MONTHLY, CUSTOM
        private LocalDate firstDueDate;
        private List<ContractItemRequest> items;
        private GuarantorRequest guarantor;
        private boolean overrideLimit;
        private String overrideReason;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ContractItemRequest {
        private UUID productId;
        private int quantity;
        private BigDecimal unitPrice;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class GuarantorRequest {
        private String name;
        private String phone;
        private String address;
        private String idDocumentType;
        private String idDocumentNumber;
        private String relationship;
        private String employer;
        private BigDecimal monthlyIncome;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RecordContractPaymentRequest {
        private BigDecimal amount;
        private String paymentMethod;
        private String reference;
        private UUID installmentId; // optional specific installment
        private String transferReference;
        private LocalDate transferDate;
        private String slipPath;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class EarlySettlementRequest {
        private BigDecimal discountAmount;
        private String paymentMethod;
        private String reference;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreditContractResponse {
        private UUID id;
        private String contractNumber;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private UUID saleId;
        private String invoiceNumber;
        private String status;
        private BigDecimal cashPrice;
        private String pricingRule;
        private BigDecimal increaseAmount;
        private BigDecimal installmentPrice;
        private BigDecimal downPayment;
        private BigDecimal financedAmount;
        private int numInstallments;
        private String frequency;
        private LocalDate firstDueDate;
        private BigDecimal installmentAmount;
        private BigDecimal remainingBalance;
        private int creditFileCompletionPct;
        private int gracePeriodDays;
        private String approvedByUsername;
        private Instant approvedAt;
        private String overrideReason;
        private String notes;
        private UUID sellerId;
        private String sellerName;
        private BigDecimal appliedRatePct;
        private Integer rateDurationMonths;
        private Instant createdAt;
        private List<ContractItemResponse> items;
        private List<GuarantorResponse> guarantors;
        private List<InstallmentResponse> schedule;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ContractItemResponse {
        private UUID id;
        private UUID productId;
        private String productNameAr;
        private String productSku;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class GuarantorResponse {
        private UUID id;
        private String name;
        private String phone;
        private String address;
        private String idDocumentType;
        private String idDocumentNumber;
        private String relationship;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreditDashboardStats {
        private long activeContractsCount;
        private BigDecimal totalOutstandingBalance;
        private long dueTodayCount;
        private long dueThisWeekCount;
        private long overdueCount;
        private long completedContractsCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CcpVerificationItemResponse {
        private UUID paymentId;
        private UUID contractId;
        private String contractNumber;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private BigDecimal amount;
        private String transferReference;
        private LocalDate transferDate;
        private String slipPath;
        private Instant paymentDate;
        private String verificationStatus;
        private String createdByUsername;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class VerifyCcpPaymentRequest {
        private boolean approved;
        private String rejectionReason;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class InstallmentReminderItem {
        private UUID contractId;
        private String contractNumber;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private int installmentNumber;
        private BigDecimal amountDue;
        private BigDecimal amountPaid;
        private BigDecimal remainingAmount;
        private LocalDate dueDate;
        private String status;
        private long daysOverdue;
        private String reminderMessage;
    }
}
