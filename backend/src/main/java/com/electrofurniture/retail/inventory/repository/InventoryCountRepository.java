package com.electrofurniture.retail.inventory.repository;

import com.electrofurniture.retail.inventory.entity.InventoryCount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryCountRepository extends JpaRepository<InventoryCount, UUID> {

    Page<InventoryCount> findByStoreIdOrderByStartedAtDesc(UUID storeId, Pageable pageable);

    List<InventoryCount> findByStoreIdAndWarehouseIdAndStatusIn(
            UUID storeId, UUID warehouseId, List<String> statuses);

    @Query(value = "SELECT nextval('inventory_count_seq')", nativeQuery = true)
    Long getNextCountSequence();
}