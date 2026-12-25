package com.electrofurniture.retail.sync.dto;

import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SyncDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncProductItem {
        private UUID id;
        private String sku;
        private String barcode;
        private String nameAr;
        private String nameFr;
        private String category;
        private BigDecimal salePrice;
        private BigDecimal costPrice;
        private boolean isAppliance;
        private boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncStockItem {
        private UUID productId;
        private UUID warehouseId;
        private BigDecimal quantity;
        private BigDecimal reservedQuantity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncCustomerItem {
        private UUID id;
        private String name;
        private String phone;
        private BigDecimal balance;
        private BigDecimal creditLimit;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncPullResponse {
        private Instant serverTime;
        private SystemSettings settings;
        @Builder.Default
        private List<SyncProductItem> products = new ArrayList<>();
        @Builder.Default
        private List<SyncStockItem> stocks = new ArrayList<>();
        @Builder.Default
        private List<SyncCustomerItem> customers = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OfflineSaleItem {
        private UUID productId;
        private String serialNumber;
        @Builder.Default
        private int quantity = 1;
        private BigDecimal unitPrice;
        private BigDecimal discountAmount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OfflinePaymentItem {
        private String paymentMethod;
        private BigDecimal amount;
        private String reference;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OfflineSale {
        private String clientReferenceId; // unique offline transaction UUID or ID
        private UUID customerId;
        private UUID warehouseId;
        private BigDecimal deliveryFee;
        private String notes;
        @Builder.Default
        private List<OfflineSaleItem> items = new ArrayList<>();
        @Builder.Default
        private List<OfflinePaymentItem> payments = new ArrayList<>();
        private Instant offlineCreatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncPushRequest {
        private String deviceId;
        @NotEmpty(message = "Sales list cannot be empty for push sync")
        private List<OfflineSale> sales;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncItemResult {
        private String clientReferenceId;
        private UUID saleId;
        private String invoiceNumber;
        private String status; // SUCCESS, ALREADY_SYNCED, FAILED
        private String errorMessage;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncPushResponse {
        private Instant serverTime;
        private int syncedCount;
        private int failedCount;
        @Builder.Default
        private List<SyncItemResult> results = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncStatusResponse {
        private Instant serverTime;
        private String status; // "ONLINE"
        private UUID storeId;
        private String version;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncSaleItem {
        private UUID id;
        private String invoiceNumber;
        private UUID customerId;
        private String customerName;
        private BigDecimal totalAmount;
        private BigDecimal paidAmount;
        private String paymentStatus;
        private String saleType;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncInstallmentItem {
        private UUID id;
        private UUID planId;
        private int installmentNumber;
        private java.time.LocalDate dueDate;
        private BigDecimal amountDue;
        private BigDecimal amountPaid;
        private String status;
        private Instant updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncPaymentItem {
        private UUID id;
        private UUID installmentId;
        private BigDecimal amount;
        private Instant paymentDate;
        private String paymentMethod;
        private Instant updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncDeletionMarker {
        private String entityType; // PRODUCT, CUSTOMER, INSTALLMENT, PAYMENT, SALE
        private UUID entityId;
        private Instant deletedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SyncChangesResponse {
        private Instant serverTime;
        private Instant since;
        private boolean hasMore;
        private int page;
        private int size;
        @Builder.Default
        private List<SyncProductItem> products = new ArrayList<>();
        @Builder.Default
        private List<SyncStockItem> stocks = new ArrayList<>();
        @Builder.Default
        private List<SyncCustomerItem> customers = new ArrayList<>();
        @Builder.Default
        private List<SyncSaleItem> sales = new ArrayList<>();
        @Builder.Default
        private List<SyncInstallmentItem> installments = new ArrayList<>();
        @Builder.Default
        private List<SyncPaymentItem> payments = new ArrayList<>();
        @Builder.Default
        private List<SyncDeletionMarker> deletions = new ArrayList<>();
    }
}
