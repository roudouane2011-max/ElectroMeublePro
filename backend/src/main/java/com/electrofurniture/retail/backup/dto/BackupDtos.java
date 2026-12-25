package com.electrofurniture.retail.backup.dto;

import com.electrofurniture.retail.devices.dto.DeviceDtos.DeviceResponse;
import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BackupDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BackupInfoResponse {
        private UUID storeId;
        private String storeName;
        private String status; // HEALTHY
        private long totalProducts;
        private long totalCustomers;
        private long totalSales;
        private long totalDevices;
        private long totalUsers;
        private Instant lastBackupAt;
        private Instant serverTime;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductBackupItem {
        private UUID id;
        private String sku;
        private String barcode;
        private String nameAr;
        private String nameFr;
        private BigDecimal salePrice;
        private BigDecimal costPrice;
        private boolean isAppliance;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerBackupItem {
        private UUID id;
        private String name;
        private String phone1;
        private BigDecimal creditBalance;
        private BigDecimal creditLimit;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BackupManifest {
        private UUID backupId;
        private UUID storeId;
        private String storeName;
        private Instant exportedAt;
        private String exportedBy;
        private String version;
        private SystemSettings settings;
        private Map<String, Long> entityCounts;
        @Builder.Default
        private List<ProductBackupItem> products = new ArrayList<>();
        @Builder.Default
        private List<CustomerBackupItem> customers = new ArrayList<>();
        @Builder.Default
        private List<DeviceResponse> devices = new ArrayList<>();
    }
}
