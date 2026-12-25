package com.electrofurniture.retail.purchases.repository;

import com.electrofurniture.retail.purchases.entity.PurchasePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PurchasePaymentRepository extends JpaRepository<PurchasePayment, UUID> {

    @Query("SELECT pp FROM PurchasePayment pp WHERE pp.purchase.id = :purchaseId ORDER BY pp.paymentDate ASC, pp.createdAt ASC")
    List<PurchasePayment> findByPurchaseId(@Param("purchaseId") UUID purchaseId);
}
