package com.electrofurniture.retail.expenses.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public class ExpenseDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateExpenseCategoryRequest {
        @NotBlank(message = "Arabic category name is required")
        private String nameAr;
        private String nameFr;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpenseCategoryResponse {
        private UUID id;
        private String nameAr;
        private String nameFr;
        private boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateExpenseRequest {
        private UUID categoryId;

        @NotBlank(message = "Expense description is required")
        private String description;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        private BigDecimal amount;

        private String paymentMethod; // CASH, CHECK, BANK_TRANSFER
        private String reference;
        private LocalDate expenseDate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpenseResponse {
        private UUID id;
        private UUID storeId;
        private UUID categoryId;
        private String categoryNameAr;
        private String categoryNameFr;
        private String description;
        private BigDecimal amount;
        private String paymentMethod;
        private String reference;
        private LocalDate expenseDate;
        private String createdByUsername;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpenseSummaryResponse {
        private BigDecimal totalAmount;
        private long count;
    }
}
