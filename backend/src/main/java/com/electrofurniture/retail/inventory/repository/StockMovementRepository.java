package com.electrofurniture.retail.inventory.repository;

import com.electrofurniture.retail.inventory.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query("SELECT sm FROM StockMovement sm WHERE sm.product.id = :productId")
    List<StockMovement> findByProductId(@Param("productId") UUID productId);

    @Query("SELECT sm FROM StockMovement sm WHERE sm.product.id = :productId ORDER BY sm.createdAt DESC")
    Page<StockMovement> findByProductIdOrderByCreatedAtDesc(@Param("productId") UUID productId, Pageable pageable);

    Page<StockMovement> findByStoreIdOrderByCreatedAtDesc(UUID storeId, Pageable pageable);

    List<StockMovement> findByReferenceTypeAndReferenceId(String referenceType, UUID referenceId);

    @Query("SELECT COUNT(sm) FROM StockMovement sm WHERE sm.createdBy.id = :userId")
    long countByCreatedById(@Param("userId") UUID userId);

    @Query("SELECT COUNT(sm) FROM StockMovement sm WHERE sm.createdBy.id = :userId AND sm.quantityChange > 0")
    long countEntriesByCreatedById(@Param("userId") UUID userId);

    @Query("SELECT COUNT(sm) FROM StockMovement sm WHERE sm.createdBy.id = :userId AND sm.quantityChange < 0")
    long countExitsByCreatedById(@Param("userId") UUID userId);
}
