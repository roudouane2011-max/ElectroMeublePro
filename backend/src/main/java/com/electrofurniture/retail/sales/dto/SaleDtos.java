package com.electrofurniture.retail.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class SaleDtos {

    @Data
    public static class CreateSaleRequest {
        private UUID customerId;

        @NotNull(message = "Warehouse ID is required for stock deduction")
        private UUID warehouseId;

        @NotEmpty(message = "Sale must contain at least one item")
        @Valid
        private List<SaleItemRequest> items;

        @Valid
        private List<SalePaymentRequest> payments;

        @Valid
        private InstallmentPlanRequest installmentPlan;

        private BigDecimal deliveryFee;
        private String notes;
        private String idempotencyKey;

        /**
         * Sale type: CASH | CREDIT | INSTALLMENT
         * If null, will be inferred from payments + installmentPlan.
         */
        private String saleType;
    }

    @Data
    public static class SaleItemRequest {
        @NotNull(message = "Product ID is required")
        private UUID productId;

        private String serialNumber;

        @Min(value = 1, message = "Quantity must be at least 1")
        private int quantity = 1;

        private BigDecimal unitPrice;
        private BigDecimal discountAmount;
    }

    @Data
    public static class SalePaymentRequest {
        @NotNull(message = "Payment method is required")
        private String paymentMethod;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
        private BigDecimal amount;

        private String reference;
    }

    /**
     * Installment plan details. When present, the sale becomes INSTALLMENT type
     * and the backend will create a full CreditContract via CreditContractService.
     */
    @Data
    public static class InstallmentPlanRequest {
        @NotNull(message = "Down payment is required")
        @DecimalMin(value = "0.00", message = "Down payment cannot be negative")
        private BigDecimal downPayment;

        @Min(value = 1, message = "Number of installments must be at least 1")
        private int numInstallments;

        private String frequency = "MONTHLY"; // MONTHLY, BIWEEKLY, WEEKLY

        private LocalDate firstDueDate;

        /** NO_INCREASE | FIXED_INCREASE | PERCENTAGE_INCREASE */
        private String pricingRule = "PERCENTAGE_INCREASE";

        /** Used when pricingRule = PERCENTAGE_INCREASE (e.g. 10 = 10%) */
        private BigDecimal increasePercent;

        /** Used when pricingRule = FIXED_INCREASE (fixed DZD amount) */
        private BigDecimal increaseFixed;

        /** Optional manager override for credit-limit breach */
        private Boolean overrideLimit;
        private String overrideReason;

        /** Optional guarantor */
        private String guarantorName;
        private String guarantorPhone;
        private String guarantorIdNumber;
        private String guarantorRelationship;
    }

    @Data
    public static class VoidSaleRequest {
        @NotNull(message = "Void reason is required")
        private String reason;
    }

    @Data
    @Builder
    public static class SaleResponse {
        private UUID id;
        private UUID storeId;
        private UUID customerId;
        private String customerName;
        private UUID sellerId;
        private String sellerUsername;
        private String invoiceNumber;
        private String status;
        private String saleType;         // CASH | CREDIT | INSTALLMENT
        private String paymentStatus;
        private BigDecimal subtotal;
        private BigDecimal discountAmount;
        private BigDecimal taxAmount;
        private BigDecimal deliveryFee;
        private BigDecimal grandTotal;
        private BigDecimal amountPaid;
        private BigDecimal amountRemaining;
        private UUID creditContractId;  // set when saleType = INSTALLMENT
        private String notes;
        private Instant saleDate;
        private List<SaleItemResponse> items;
        private List<SalePaymentResponse> payments;
    }

    @Data
    @Builder
    public static class SaleItemResponse {
        private UUID id;
        private UUID productId;
        private String productSku;
        private String productNameAr;
        private UUID serialNumberId;
        private String serialNumber;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal discountAmount;
        private BigDecimal taxAmount;
        private BigDecimal lineTotal;
    }

    @Data
    @Builder
    public static class SalePaymentResponse {
        private UUID id;
        private String paymentMethod;
        private BigDecimal amount;
        private String reference;
        private Instant paymentDate;
        private String createdByUsername;
    }
}