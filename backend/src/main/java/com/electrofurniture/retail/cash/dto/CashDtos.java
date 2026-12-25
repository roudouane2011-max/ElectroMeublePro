package com.electrofurniture.retail.cash.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public class CashDtos {

    @Data
    public static class OpenRegisterRequest {
        @NotNull(message = "Opening balance is required")
        @DecimalMin(value = "0.00", message = "Opening balance cannot be negative")
        private BigDecimal openingBalance;
        private String notes;
    }

    @Data
    public static class CloseRegisterRequest {
        @NotNull(message = "Actual cash counted is required")
        @DecimalMin(value = "0.00", message = "Actual cash cannot be negative")
        private BigDecimal actualBalance;
        private String notes;
    }

    @Data
    public static class CashMovementRequest {
        @NotBlank(message = "Transaction type is required")
        private String transactionType; // DEPOSIT, WITHDRAWAL, EXPENSE, ADJUSTMENT

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        private BigDecimal amount;

        private String notes;
    }

    @Data
    @Builder
    public static class CashRegisterResponse {
        private UUID id;
        private UUID storeId;
        private UUID userId;
        private String username;
        private LocalDate openDate;
        private LocalDate closeDate;
        private BigDecimal openingBalance;
        private BigDecimal expectedBalance;
        private BigDecimal actualBalance;
        private BigDecimal difference;
        private String status;
        private String notes;
        private String openedByUsername;
        private String closedByUsername;
    }

    @Data
    @Builder
    public static class CashTransactionResponse {
        private UUID id;
        private UUID registerId;
        private String transactionType;
        private BigDecimal amount;
        private String referenceType;
        private UUID referenceId;
        private String notes;
        private String createdByUsername;
        private Instant createdAt;
    }
}
