package com.electrofurniture.retail.purchases.dto;

import jakarta.validation.constraints.DecimalMin;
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

public class PurchaseDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreatePurchaseRequest {
        @NotNull(message = "Supplier ID is required")
        private UUID supplierId;

        @NotBlank(message = "Invoice number is required")
        private String invoiceNumber;

        private LocalDate invoiceDate;
        private LocalDate receivedDate;
        private LocalDate dueDate;
        private String paymentTerms;

        private BigDecimal extraCosts; // e.g. shipping/freight for landed cost allocation
        private String controlTotalNote;
        private String fileUrl;
        private String idempotencyKey;
        private Boolean confirmImmediately;

        @NotNull(message = "Purchase items cannot be null")
        @Builder.Default
        private List<PurchaseItemRequest> items = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConfirmPurchaseRequest {
        private java.util.Map<UUID, List<String>> itemSerialNumbers;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseItemRequest {
        @NotNull(message = "Product ID is required")
        private UUID productId;

        @NotNull(message = "Warehouse ID is required")
        private UUID warehouseId;

        private UUID locationId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.0", message = "Unit price cannot be negative")
        private BigDecimal unitPrice;

        private BigDecimal discountAmount;
        private BigDecimal taxAmount;

        // Serial numbers for tracked appliances (optional)
        @Builder.Default
        private List<String> serialNumbers = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchasePaymentRequest {
        @NotBlank(message = "Payment method is required")
        private String paymentMethod; // CASH, CHECK, BANK_TRANSFER, PROMISSORY_NOTE

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        private BigDecimal amount;

        private String reference;
        private LocalDate paymentDate;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VoidPurchaseRequest {
        @NotBlank(message = "Void reason is required")
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseResponse {
        private UUID id;
        private UUID storeId;
        private UUID supplierId;
        private String supplierName;
        private String invoiceNumber;
        private String status;
        private LocalDate invoiceDate;
        private LocalDate receivedDate;
        private LocalDate dueDate;
        private String paymentTerms;
        private BigDecimal subtotal;
        private BigDecimal taxTotal;
        private BigDecimal extraCosts;
        private BigDecimal grandTotal;
        private BigDecimal amountPaid;
        private BigDecimal amountRemaining;
        private String controlTotalNote;
        private String fileUrl;
        private String idempotencyKey;
        private String createdByUsername;
        private Instant createdAt;
        private Instant confirmedAt;
        private String voidReason;
        private List<PurchaseItemResponse> items;
        private List<PurchasePaymentResponse> payments;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseItemResponse {
        private UUID id;
        private UUID productId;
        private String productName;
        private String productSku;
        private UUID warehouseId;
        private String warehouseName;
        private UUID locationId;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal discountAmount;
        private BigDecimal taxAmount;
        private BigDecimal lineTotal;
        private BigDecimal landedCostShare;
        private BigDecimal purchaseCostSnapshot;
        private List<String> serialNumbers;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchasePaymentResponse {
        private UUID id;
        private UUID purchaseId;
        private String paymentMethod;
        private BigDecimal amount;
        private String reference;
        private LocalDate paymentDate;
        private String notes;
        private String createdByUsername;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InvoiceScanRequest {
        private UUID supplierId;
        @NotBlank(message = "File URL is required")
        private String fileUrl;
        private String imageSha256;
        private String rawAiJson;
        private String model;
        private BigDecimal confidenceSummary;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InvoiceScanCorrectionRequest {
        @NotBlank(message = "Field name is required")
        private String fieldName;
        private String aiValue;
        @NotBlank(message = "Final value is required")
        private String finalValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InvoiceScanResponse {
        private UUID id;
        private UUID supplierId;
        private String supplierName;
        private String fileUrl;
        private String imageSha256;
        private String status;
        private String rawAiJson;
        private String model;
        private BigDecimal confidenceSummary;
        private UUID convertedPurchaseId;
        private String createdByUsername;
        private Instant createdAt;
    }
}
