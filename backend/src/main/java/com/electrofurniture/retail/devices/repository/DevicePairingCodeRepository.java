package com.electrofurniture.retail.devices.repository;

import com.electrofurniture.retail.devices.entity.DevicePairingCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DevicePairingCodeRepository extends JpaRepository<DevicePairingCode, UUID> {

    Optional<DevicePairingCode> findByPairingCodeAndUsedFalseAndExpiresAtAfter(String pairingCode, Instant now);

    Optional<DevicePairingCode> findByPairingCode(String pairingCode);
}
