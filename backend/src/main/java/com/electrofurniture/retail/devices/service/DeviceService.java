package com.electrofurniture.retail.devices.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.devices.dto.DeviceDtos.*;
import com.electrofurniture.retail.devices.entity.Device;
import com.electrofurniture.retail.devices.entity.DevicePairingCode;
import com.electrofurniture.retail.devices.repository.DevicePairingCodeRepository;
import com.electrofurniture.retail.devices.repository.DeviceRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final DevicePairingCodeRepository devicePairingCodeRepository;
    private final StoreRepository storeRepository;
    private final AuditService auditService;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional
    public DeviceResponse registerOrUpdateDevice(UUID storeId, RegisterDeviceRequest request, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Optional<Device> existingOpt = deviceRepository.findByDeviceId(request.getDeviceId());
        Device device;
        boolean isNew = false;

        if (existingOpt.isPresent()) {
            device = existingOpt.orElseThrow();
            if (!device.getStore().getId().equals(storeId)) {
                throw new BusinessException("DEVICE_CONFLICT", "Device already registered to another store");
            }
            device.setDeviceName(request.getDeviceName());
            if (request.getPlatform() != null) {
                device.setPlatform(request.getPlatform());
            }
            device.setUser(currentUser);
            device.setActive(true);
            device.setLastSeen(Instant.now());
        } else {
            isNew = true;
            device = new Device();
            device.setStore(store);
            device.setUser(currentUser);
            device.setDeviceId(request.getDeviceId());
            device.setDeviceName(request.getDeviceName());
            device.setPlatform(request.getPlatform() != null ? request.getPlatform() : "GENERIC_POS");
            device.setActive(true);
            device.setLastSeen(Instant.now());
        }

        Device saved = deviceRepository.save(device);

        auditService.log(storeId, currentUser,
                isNew ? "DEVICE_REGISTERED" : "DEVICE_RECONNECTED",
                "DEVICE", saved.getId(), null, saved.getDeviceName() + " (" + saved.getDeviceId() + ")");

        log.info("Device {} (ID: {}) registered for store {}", saved.getDeviceName(), saved.getDeviceId(), storeId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public List<DeviceResponse> listDevices(UUID storeId) {
        return deviceRepository.findByStoreIdOrderByRegisteredAtDesc(storeId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public DeviceResponse getDevice(UUID storeId, UUID id) {
        Device device = deviceRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", id));
        return toResponse(device);
    }

    @Transactional
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER')")
    public DeviceResponse updateDevice(UUID storeId, UUID id, UpdateDeviceRequest request, User currentUser) {
        Device device = deviceRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", id));

        String oldName = device.getDeviceName();
        if (request.getDeviceName() != null) {
            device.setDeviceName(request.getDeviceName());
        }
        if (request.getPlatform() != null) {
            device.setPlatform(request.getPlatform());
        }
        if (request.getActive() != null) {
            device.setActive(request.getActive());
        }

        Device saved = deviceRepository.save(device);

        auditService.log(storeId, currentUser, "DEVICE_UPDATED", "DEVICE", saved.getId(),
                oldName, saved.getDeviceName() + " (Active=" + saved.isActive() + ")");

        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER')")
    public DeviceResponse toggleDeviceActive(UUID storeId, UUID id, User currentUser) {
        Device device = deviceRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", id));

        boolean oldStatus = device.isActive();
        device.setActive(!oldStatus);
        Device saved = deviceRepository.save(device);

        auditService.log(storeId, currentUser, "DEVICE_TOGGLE_ACTIVE", "DEVICE", saved.getId(),
                String.valueOf(oldStatus), String.valueOf(saved.isActive()));

        return toResponse(saved);
    }

    @Transactional
    public void recordHeartbeat(UUID storeId, String deviceId) {
        deviceRepository.findByDeviceId(deviceId).ifPresent(device -> {
            if (device.getStore().getId().equals(storeId)) {
                device.setLastSeen(Instant.now());
                deviceRepository.save(device);
            }
        });
    }

    @Transactional
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER')")
    public void deleteDevice(UUID storeId, UUID id, User currentUser) {
        Device device = deviceRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", id));

        auditService.log(storeId, currentUser, "DEVICE_DELETED", "DEVICE", device.getId(),
                device.getDeviceName(), null);

        deviceRepository.delete(device);
    }

    @Transactional
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public PairingCodeResponse generatePairingCode(UUID storeId, User currentUser, String serverUrl) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        // Generate 6-digit alphanumeric code
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
        }
        String code = sb.toString();

        DevicePairingCode pairingCode = new DevicePairingCode();
        pairingCode.setStore(store);
        pairingCode.setPairingCode(code);
        pairingCode.setServerUrl(serverUrl != null && !serverUrl.isBlank() ? serverUrl : "http://localhost:8085");
        pairingCode.setCreatedBy(currentUser);
        pairingCode.setExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
        pairingCode.setUsed(false);

        devicePairingCodeRepository.save(pairingCode);

        auditService.log(storeId, currentUser, "PAIRING_CODE_GENERATED", "DEVICE", null,
                null, "Code valid for 5 minutes");

        return PairingCodeResponse.builder()
                .pairingCode(code)
                .serverUrl(pairingCode.getServerUrl())
                .expiresAt(pairingCode.getExpiresAt())
                .storeId(store.getId())
                .storeName(store.getName())
                .build();
    }

    @Transactional
    public DeviceResponse pairDevice(PairDeviceRequest request) {
        DevicePairingCode pairing = devicePairingCodeRepository
                .findByPairingCodeAndUsedFalseAndExpiresAtAfter(request.getPairingCode().trim().toUpperCase(), Instant.now())
                .orElseThrow(() -> new BusinessException("INVALID_PAIRING_CODE", "Pairing code is invalid or has expired"));

        pairing.setUsed(true);
        pairing.setUsedByDeviceId(request.getDeviceId());
        devicePairingCodeRepository.save(pairing);

        Store store = pairing.getStore();
        Optional<Device> existingOpt = deviceRepository.findByDeviceId(request.getDeviceId());
        Device device;
        boolean isNew = false;

        if (existingOpt.isPresent()) {
            device = existingOpt.orElseThrow();
            if (!device.getStore().getId().equals(store.getId())) {
                throw new BusinessException("DEVICE_CONFLICT", "Device is already associated with another store");
            }
            device.setDeviceName(request.getDeviceName());
            if (request.getPlatform() != null) device.setPlatform(request.getPlatform());
            device.setModel(request.getModel());
            device.setAppVersion(request.getAppVersion());
            device.setDeviceFingerprint(request.getDeviceFingerprint());
            device.setActive(true);
            device.setRevoked(false);
            device.setRevokedAt(null);
            device.setLastSeen(Instant.now());
        } else {
            isNew = true;
            device = new Device();
            device.setStore(store);
            device.setDeviceId(request.getDeviceId());
            device.setDeviceName(request.getDeviceName());
            device.setPlatform(request.getPlatform() != null ? request.getPlatform() : "ANDROID");
            device.setModel(request.getModel());
            device.setAppVersion(request.getAppVersion());
            device.setDeviceFingerprint(request.getDeviceFingerprint());
            device.setUser(pairing.getCreatedBy());
            device.setActive(true);
            device.setRevoked(false);
            device.setLastSeen(Instant.now());
        }

        Device saved = deviceRepository.save(device);

        auditService.log(store.getId(), pairing.getCreatedBy(),
                isNew ? "DEVICE_PAIRED_NEW" : "DEVICE_REPAIRED",
                "DEVICE", saved.getId(), null, saved.getDeviceName() + " (" + saved.getDeviceId() + ")");

        log.info("Mobile device paired: {} (ID: {}) for store {}", saved.getDeviceName(), saved.getDeviceId(), store.getId());
        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('DEVICE_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public DeviceResponse revokeDevice(UUID storeId, UUID id, RevokeDeviceRequest request, User currentUser) {
        Device device = deviceRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", id));

        device.setActive(false);
        device.setRevoked(true);
        device.setRevokedAt(Instant.now());
        Device saved = deviceRepository.save(device);

        String reason = (request != null && request.getReason() != null) ? request.getReason() : "Manually revoked by admin";
        auditService.log(storeId, currentUser, "DEVICE_REVOKED", "DEVICE", saved.getId(),
                "Active", "Revoked: " + reason);

        log.warn("Device {} revoked by user {}. Reason: {}", saved.getDeviceId(), currentUser.getUsername(), reason);
        return toResponse(saved);
    }

    private DeviceResponse toResponse(Device device) {
        return DeviceResponse.builder()
                .id(device.getId())
                .storeId(device.getStoreId())
                .userId(device.getUserId())
                .username(device.getUser() != null ? device.getUser().getUsername() : null)
                .deviceId(device.getDeviceId())
                .deviceName(device.getDeviceName())
                .platform(device.getPlatform())
                .model(device.getModel())
                .appVersion(device.getAppVersion())
                .deviceFingerprint(device.getDeviceFingerprint())
                .active(device.isActive())
                .revoked(device.isRevoked())
                .revokedAt(device.getRevokedAt())
                .lastSeen(device.getLastSeen())
                .registeredAt(device.getRegisteredAt())
                .build();
    }
}
