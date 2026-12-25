package com.electrofurniture.retail.returns.repository;

import com.electrofurniture.retail.returns.entity.SaleReturnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SaleReturnItemRepository extends JpaRepository<SaleReturnItem, UUID> {

    List<SaleReturnItem> findBySaleItemId(UUID saleItemId);

    @Query("SELECT COALESCE(SUM(ri.quantity), 0) FROM SaleReturnItem ri " +
           "WHERE ri.saleItemId = :saleItemId AND ri.saleReturn.status <> 'REJECTED'")
    long sumReturnedQuantityBySaleItemId(UUID saleItemId);
}