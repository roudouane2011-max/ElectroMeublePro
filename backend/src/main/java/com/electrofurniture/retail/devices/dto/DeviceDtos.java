package com.electrofurniture.retail.devices.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

public class DeviceDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RegisterDeviceRequest {
        @NotBlank(message = "Device ID is required")
        private String deviceId;

        @NotBlank(message = "Device name is required")
        private String deviceName;

        private String platform; // WINDOWS, ANDROID, IOS, WEB_POS, TABLET, SCANNER
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateDeviceRequest {
        private String deviceName;
        private String platform;
        private Boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HeartbeatRequest {
        @NotBlank(message = "Device ID is required")
        private String deviceId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PairingCodeResponse {
        private String pairingCode;
        private String serverUrl;
        private Instant expiresAt;
        private UUID storeId;
        private String storeName;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PairDeviceRequest {
        @NotBlank(message = "Pairing code is required")
        private String pairingCode;

        @NotBlank(message = "Device ID is required")
        private String deviceId;

        @NotBlank(message = "Device name is required")
        private String deviceName;

        private String platform; // ANDROID, IOS, TABLET, etc.
        private String model;
        private String appVersion;
        private String deviceFingerprint;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RevokeDeviceRequest {
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeviceResponse {
        private UUID id;
        private UUID storeId;
        private UUID userId;
        private String username;
        private String deviceId;
        private String deviceName;
        private String platform;
        private String model;
        private String appVersion;
        private String deviceFingerprint;
        private boolean active;
        private boolean revoked;
        private Instant revokedAt;
        private Instant lastSeen;
        private Instant registeredAt;
    }
}
