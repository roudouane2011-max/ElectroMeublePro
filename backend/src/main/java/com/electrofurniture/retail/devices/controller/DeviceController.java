package com.electrofurniture.retail.devices.controller;

import com.electrofurniture.retail.devices.dto.DeviceDtos.*;
import com.electrofurniture.retail.devices.service.DeviceService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
@Tag(name = "Device Management", description = "POS terminals, tablets, and barcode scanners")
public class DeviceController {

    private final DeviceService deviceService;

    @PostMapping("/register")
    @Operation(summary = "Register or reconnect a POS terminal/device")
    public ResponseEntity<DeviceResponse> registerDevice(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody RegisterDeviceRequest request) {
        return ResponseEntity.ok(deviceService.registerOrUpdateDevice(user.getStoreId(), request, user));
    }

    @GetMapping
    @Operation(summary = "List all registered devices for the store")
    public ResponseEntity<List<DeviceResponse>> listDevices(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(deviceService.listDevices(user.getStoreId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get device details")
    public ResponseEntity<DeviceResponse> getDevice(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(deviceService.getDevice(user.getStoreId(), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update device metadata")
    public ResponseEntity<DeviceResponse> updateDevice(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDeviceRequest request) {
        return ResponseEntity.ok(deviceService.updateDevice(user.getStoreId(), id, request, user));
    }

    @PatchMapping("/{id}/toggle")
    @Operation(summary = "Toggle active status for a device")
    public ResponseEntity<DeviceResponse> toggleDevice(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(deviceService.toggleDeviceActive(user.getStoreId(), id, user));
    }

    @PostMapping("/heartbeat")
    @Operation(summary = "Send device heartbeat to update last seen timestamp")
    public ResponseEntity<Void> heartbeat(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody HeartbeatRequest request) {
        deviceService.recordHeartbeat(user.getStoreId(), request.getDeviceId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/pairing-code")
    @Operation(summary = "Generate a 5-minute QR pairing code for mobile setup")
    public ResponseEntity<PairingCodeResponse> generatePairingCode(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String serverUrl) {
        return ResponseEntity.ok(deviceService.generatePairingCode(user.getStoreId(), user, serverUrl));
    }

    @PostMapping("/pair")
    @Operation(summary = "Pair a mobile device using a pairing code (public endpoint)")
    public ResponseEntity<DeviceResponse> pairDevice(
            @Valid @RequestBody PairDeviceRequest request) {
        return ResponseEntity.ok(deviceService.pairDevice(request));
    }

    @PostMapping("/{id}/revoke")
    @Operation(summary = "Revoke mobile device access")
    public ResponseEntity<DeviceResponse> revokeDevice(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody(required = false) RevokeDeviceRequest request) {
        return ResponseEntity.ok(deviceService.revokeDevice(user.getStoreId(), id, request, user));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deregister and delete a device")
    public ResponseEntity<Void> deleteDevice(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        deviceService.deleteDevice(user.getStoreId(), id, user);
        return ResponseEntity.noContent().build();
    }
}
