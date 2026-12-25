package com.electrofurniture.retail.suppliers.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class SupplierDtos {

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CreateSupplierRequest {
        @NotBlank(message = "Supplier name is required")
        private String name;
        private String contactName;
        private String phone;
        private String email;
        private String address;
        private String taxId;
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UpdateSupplierRequest {
        @NotBlank(message = "Supplier name is required")
        private String name;
        private String contactName;
        private String phone;
        private String email;
        private String address;
        private String taxId;
        private Boolean active;
    }

    @Data
    @Builder
    public static class SupplierResponse {
        private UUID id;
        private UUID storeId;
        private String name;
        private String contactName;
        private String phone;
        private String email;
        private String address;
        private String taxId;
        private BigDecimal creditBalance;
        private boolean active;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class SupplierTransactionResponse {
        private UUID id;
        private UUID supplierId;
        private String transactionType;
        private BigDecimal amount;
        private String reference;
        private UUID referenceId;
        private String note;
        private String createdByUsername;
        private Instant createdAt;
    }
}
