package com.electrofurniture.retail.warranties.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class WarrantyDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateWarrantyRequest {
        @NotNull(message = "Product ID is required")
        private UUID productId;

        private UUID serialNumberId;
        private UUID customerId;
        private UUID saleId;
        private LocalDate startDate;

        @NotNull(message = "Duration in months is required")
        @Min(value = 1, message = "Duration must be at least 1 month")
        private Integer durationMonths;

        private String terms;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarrantyResponse {
        private UUID id;
        private UUID productId;
        private String productName;
        private String productSku;
        private UUID serialNumberId;
        private String serialNumberValue;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private UUID saleId;
        private String saleInvoiceNumber;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer durationMonths;
        private String terms;
        private String status;
        private Instant createdAt;
        @Builder.Default
        private List<WarrantyClaimResponse> claims = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateWarrantyClaimRequest {
        @NotBlank(message = "Problem description is required")
        private String problemDescription;

        private String deviceCondition;
        private UUID supplierId;
        private String repairCenter;
        private LocalDate claimDate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateWarrantyClaimStatusRequest {
        @NotBlank(message = "Status is required")
        private String status; // OPEN, RECEIVED, IN_REPAIR, WAITING_PART, READY, DELIVERED, REJECTED

        private String actionTaken;
        private BigDecimal repairCost;
        private String repairCenter;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarrantyClaimResponse {
        private UUID id;
        private UUID warrantyId;
        private UUID customerId;
        private String customerName;
        private String claimNumber;
        private LocalDate claimDate;
        private String problemDescription;
        private String deviceCondition;
        private String actionTaken;
        private UUID supplierId;
        private String supplierName;
        private String repairCenter;
        private BigDecimal repairCost;
        private String status;
        private Instant receivedAt;
        private Instant deliveredAt;
        private String createdByUsername;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarrantyCheckResponse {
        private boolean found;
        private boolean valid;
        private String serialNumber;
        private String productName;
        private String productSku;
        private String customerName;
        private LocalDate startDate;
        private LocalDate endDate;
        private long daysRemaining;
        private String status;
        private UUID warrantyId;
    }
}
