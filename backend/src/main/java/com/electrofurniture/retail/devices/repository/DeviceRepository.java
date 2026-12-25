package com.electrofurniture.retail.devices.repository;

import com.electrofurniture.retail.devices.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {

    Optional<Device> findByDeviceId(String deviceId);

    @Query("SELECT d FROM Device d WHERE d.store.id = :storeId ORDER BY d.registeredAt DESC")
    List<Device> findByStoreIdOrderByRegisteredAtDesc(@Param("storeId") UUID storeId);

    @Query("SELECT d FROM Device d WHERE d.store.id = :storeId AND d.active = true ORDER BY d.registeredAt DESC")
    List<Device> findByStoreIdAndActiveTrue(@Param("storeId") UUID storeId);

    @Query("SELECT d FROM Device d WHERE d.id = :id AND d.store.id = :storeId")
    Optional<Device> findByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    @Query("SELECT COUNT(d) FROM Device d WHERE d.store.id = :storeId")
    long countByStoreId(@Param("storeId") UUID storeId);
}
