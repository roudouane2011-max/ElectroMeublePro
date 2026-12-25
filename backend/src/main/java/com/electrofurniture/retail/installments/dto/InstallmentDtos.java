package com.electrofurniture.retail.installments.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class InstallmentDtos {

    @Data
    public static class RecordInstallmentPaymentRequest {
        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
        private BigDecimal amount;

        private String paymentMethod = "CASH";
        private String reference;
    }

    @Data
    @Builder
    public static class InstallmentPlanResponse {
        private UUID id;
        private UUID saleId;
        private String invoiceNumber;
        private UUID customerId;
        private String customerName;
        private BigDecimal totalAmount;
        private BigDecimal downPayment;
        private BigDecimal remainingAmount;
        private int numInstallments;
        private String frequency;
        private LocalDate firstDueDate;
        private BigDecimal installmentAmount;
        private BigDecimal lastInstallmentAdjustment;
        private String status;
        private Instant createdAt;
        private List<InstallmentResponse> installments;
    }

    @Data
    @Builder
    public static class InstallmentResponse {
        private UUID id;
        private UUID planId;
        private int installmentNumber;
        private BigDecimal amountDue;
        private BigDecimal amountPaid;
        private BigDecimal remainingAmount;
        private LocalDate dueDate;
        private Instant paidDate;
        private String status;
    }
}
