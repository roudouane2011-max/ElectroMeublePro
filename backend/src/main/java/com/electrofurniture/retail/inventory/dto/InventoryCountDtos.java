package com.electrofurniture.retail.inventory.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class InventoryCountDtos {

    @Data
    public static class CreateCountRequest {
        @NotNull
        private UUID warehouseId;
        private String notes;
        private Boolean includeZeroStock; // default false
    }

    @Data
    public static class RecordCountRequest {
        private List<ItemCountEntry> items;
        private String notes;
    }

    @Data
    public static class ItemCountEntry {
        @NotNull
        private UUID productId;
        private Integer countedQty;   // null = not counted yet
        private String notes;
    }

    @Data @Builder
    public static class InventoryCountResponse {
        private UUID id;
        private String countNumber;
        private UUID storeId;
        private UUID warehouseId;
        private String warehouseName;
        private String status;
        private String notes;
        private Instant startedAt;
        private Instant completedAt;
        private String startedByName;
        private String completedByName;
        private int totalItems;
        private int itemsWithDifference;
        private int totalShortageQty;
        private int totalSurplusQty;
        private List<InventoryCountItemResponse> items;
    }

    @Data @Builder
    public static class InventoryCountItemResponse {
        private UUID id;
        private UUID productId;
        private String productSku;
        private String productNameAr;
        private int expectedQty;
        private Integer countedQty;
        private Integer difference;
        private String notes;
    }
}