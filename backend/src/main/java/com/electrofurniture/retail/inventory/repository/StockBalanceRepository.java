package com.electrofurniture.retail.inventory.repository;

import com.electrofurniture.retail.inventory.entity.StockBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StockBalanceRepository extends JpaRepository<StockBalance, UUID> {

    Optional<StockBalance> findByProductIdAndWarehouseIdAndLocationId(UUID productId, UUID warehouseId, UUID locationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM StockBalance b WHERE b.product.id = :productId AND b.warehouse.id = :warehouseId")
    List<StockBalance> lockByProductAndWarehouse(@Param("productId") UUID productId, @Param("warehouseId") UUID warehouseId);

    @Query("SELECT COALESCE(SUM(b.quantityAvailable), 0) FROM StockBalance b WHERE b.product.id = :productId")
    int getTotalAvailable(@Param("productId") UUID productId);

    @Query("SELECT b.product.id, COALESCE(SUM(b.quantityAvailable), 0) FROM StockBalance b WHERE b.product.id IN :productIds GROUP BY b.product.id")
    List<Object[]> getTotalAvailableForProducts(@Param("productIds") List<UUID> productIds);

    @Query("SELECT COALESCE(SUM(b.quantityAvailable), 0) FROM StockBalance b " +
           "WHERE b.product.id = :productId AND b.warehouse.id = :warehouseId")
    int getAvailableInWarehouse(@Param("productId") UUID productId, @Param("warehouseId") UUID warehouseId);

    @Query("SELECT b FROM StockBalance b WHERE b.product.id = :productId")
    List<StockBalance> findByProductId(@Param("productId") UUID productId);

    @Query("SELECT b FROM StockBalance b JOIN FETCH b.product p JOIN FETCH b.warehouse w " +
           "WHERE w.store.id = :storeId AND b.quantityAvailable <= :threshold")
    List<StockBalance> findLowStock(@Param("storeId") UUID storeId, @Param("threshold") int threshold);

    @Query("SELECT b FROM StockBalance b JOIN FETCH b.product JOIN FETCH b.warehouse " +
           "WHERE b.warehouse.store.id = :storeId")
    List<StockBalance> findStockBalancesForValuation(@Param("storeId") UUID storeId, @Param("warehouseId") UUID ignored);

    // ── Used by SyncService (offline catalog pull) ──
    @Query("SELECT b FROM StockBalance b JOIN FETCH b.product JOIN FETCH b.warehouse " +
           "WHERE b.warehouse.store.id = :storeId")
    List<StockBalance> findByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT b FROM StockBalance b JOIN FETCH b.product JOIN FETCH b.warehouse " +
           "WHERE b.warehouse.store.id = :storeId AND b.warehouse.id = :warehouseId")
    List<StockBalance> findByStoreIdAndWarehouseId(@Param("storeId") UUID storeId, @Param("warehouseId") UUID warehouseId);
}