package com.electrofurniture.retail.deliveries.dto;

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

public class DeliveryDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateDeliveryRequest {
        @NotNull(message = "Sale ID is required")
        private UUID saleId;

        private String customerAddress;
        private String customerPhone;
        private LocalDate scheduledDate;
        private String driverName;
        private String vehicle;
        private BigDecimal deliveryFee;
        private String notes;

        @Builder.Default
        private List<DeliveryItemRequest> items = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItemRequest {
        @NotNull(message = "Sale item ID is required")
        private UUID saleItemId;

        @NotNull(message = "Product ID is required")
        private UUID productId;

        @NotNull(message = "Quantity is required")
        private Integer quantity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateDeliveryStatusRequest {
        @NotBlank(message = "Status is required")
        private String status; // PENDING, PREPARING, READY, OUT_FOR_DELIVERY, DELIVERED, FAILED, CANCELLED

        private String notes;
        private String driverName;
        private String vehicle;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CompleteDeliveryRequest {
        private String recipientName;
        private String recipientSignatureUrl;
        private String proofPhotoUrl;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryResponse {
        private UUID id;
        private UUID storeId;
        private UUID saleId;
        private String saleInvoiceNumber;
        private UUID customerId;
        private String customerName;
        private String deliveryNumber;
        private String customerAddress;
        private String customerPhone;
        private LocalDate scheduledDate;
        private String driverName;
        private String vehicle;
        private BigDecimal deliveryFee;
        private String notes;
        private String status;
        private String recipientName;
        private String recipientSignatureUrl;
        private String proofPhotoUrl;
        private Instant deliveredAt;
        private String createdByUsername;
        private Instant createdAt;
        @Builder.Default
        private List<DeliveryItemResponse> items = new ArrayList<>();
        @Builder.Default
        private List<DeliveryStatusHistoryResponse> statusHistory = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItemResponse {
        private UUID id;
        private UUID saleItemId;
        private UUID productId;
        private String productName;
        private String productSku;
        private Integer quantity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryStatusHistoryResponse {
        private UUID id;
        private String oldStatus;
        private String newStatus;
        private String notes;
        private String changedByUsername;
        private Instant changedAt;
    }
}
