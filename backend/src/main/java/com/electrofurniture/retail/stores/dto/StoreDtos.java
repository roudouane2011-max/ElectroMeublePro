package com.electrofurniture.retail.stores.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public class StoreDtos {

    @Data
    public static class UpdateStoreRequest {
        @NotBlank(message = "Store name is required")
        private String name;
        private String address;
        private String phone;
        private String taxId;
        private String logoUrl;
        private Map<String, Object> settings;
    }

    @Data
    @Builder
    public static class StoreResponse {
        private UUID id;
        private String name;
        private String address;
        private String phone;
        private String taxId;
        private String logoUrl;
        private Map<String, Object> settings;
        private Instant createdAt;
    }
}
