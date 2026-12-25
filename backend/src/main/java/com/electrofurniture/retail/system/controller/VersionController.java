package com.electrofurniture.retail.system.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/version")
@Tag(name = "System & Version", description = "Server compatibility handshake and version metadata")
public class VersionController {

    public static final String APP_VERSION = "1.0.0";
    public static final String MIN_MOBILE_VERSION = "1.0.0";
    public static final int PROTOCOL_VERSION = 1;

    @Data
    @Builder
    public static class VersionResponse {
        private String appVersion;
        private String minMobileVersion;
        private int protocolVersion;
        private Instant serverTime;
        private String hostName;
        private String hostAddress;
        private String environment;
    }

    @GetMapping
    @Operation(summary = "Get server version and mobile compatibility info")
    public ResponseEntity<VersionResponse> getVersion() {
        String host = "localhost";
        String ip = "127.0.0.1";
        try {
            InetAddress local = InetAddress.getLocalHost();
            host = local.getHostName();
            ip = local.getHostAddress();
        } catch (Exception ignored) {}

        return ResponseEntity.ok(VersionResponse.builder()
                .appVersion(APP_VERSION)
                .minMobileVersion(MIN_MOBILE_VERSION)
                .protocolVersion(PROTOCOL_VERSION)
                .serverTime(Instant.now())
                .hostName(host)
                .hostAddress(ip)
                .environment("LOCAL_LAN")
                .build());
    }
}
