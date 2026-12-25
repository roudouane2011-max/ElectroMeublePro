package com.electrofurniture.retail.purchases.repository;

import com.electrofurniture.retail.purchases.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, UUID> {

    @Query("SELECT pi FROM PurchaseItem pi WHERE pi.purchase.id = :purchaseId")
    List<PurchaseItem> findByPurchaseId(@Param("purchaseId") UUID purchaseId);

    @Modifying
    @Query("DELETE FROM PurchaseItem pi WHERE pi.purchase.id = :purchaseId")
    void deleteByPurchaseId(@Param("purchaseId") UUID purchaseId);
}
