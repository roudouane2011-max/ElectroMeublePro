package com.electrofurniture.retail.products.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class SerialDtos {

    @Data
    public static class RegisterSerialsRequest {
        @NotEmpty(message = "At least one serial number is required")
        private List<String> serialNumbers;
    }

    @Data
    @Builder
    public static class SerialResponse {
        private UUID id;
        private UUID productId;
        private String serialNumber;
        private String serialStatus;
        private Instant soldAt;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class SerialLookupResponse {
        private UUID id;
        private UUID productId;
        private String productSku;
        private String productNameAr;
        private String serialNumber;
        private String serialStatus;
        private int warrantyMonths;
        private Instant soldAt;
        private Instant createdAt;
    }
}
