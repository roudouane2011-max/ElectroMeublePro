package com.electrofurniture.retail.licensing.client.dto;

public record HandshakeRequestDto(
        String hardwareGuid,
        String installationId,
        String deviceName,
        String appVersion,
        String osVersion,
        String clientTimestamp,
        String productCode
) {}
