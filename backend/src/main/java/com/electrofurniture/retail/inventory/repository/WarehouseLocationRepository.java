package com.electrofurniture.retail.inventory.repository;

import com.electrofurniture.retail.inventory.entity.WarehouseLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WarehouseLocationRepository extends JpaRepository<WarehouseLocation, UUID> {
    List<WarehouseLocation> findByWarehouseIdAndActiveTrue(UUID warehouseId);
    Optional<WarehouseLocation> findByWarehouseIdAndCode(UUID warehouseId, String code);
}
