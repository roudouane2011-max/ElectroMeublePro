package com.electrofurniture.retail.inventory.repository;

import com.electrofurniture.retail.inventory.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {
    @Query("SELECT w FROM Warehouse w WHERE w.store.id = :storeId AND w.active = true")
    List<Warehouse> findByStoreIdAndActiveTrue(@Param("storeId") UUID storeId);
}