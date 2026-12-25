package com.electrofurniture.retail.purchases.repository;

import com.electrofurniture.retail.purchases.entity.Purchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {

    @Query("SELECT p FROM Purchase p WHERE p.id = :id AND p.deletedAt IS NULL")
    Optional<Purchase> findActiveById(@Param("id") UUID id);

    @Query("SELECT p FROM Purchase p WHERE p.id = :id AND p.store.id = :storeId AND p.deletedAt IS NULL")
    Optional<Purchase> findActiveByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    @Query("SELECT p FROM Purchase p WHERE p.supplier.id = :supplierId AND p.invoiceNumber = :invoiceNumber AND p.deletedAt IS NULL")
    Optional<Purchase> findBySupplierIdAndInvoiceNumber(@Param("supplierId") UUID supplierId, @Param("invoiceNumber") String invoiceNumber);

    @Query("SELECT p FROM Purchase p WHERE p.idempotencyKey = :idempotencyKey")
    Optional<Purchase> findByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);

    @Query("SELECT p FROM Purchase p WHERE p.store.id = :storeId " +
           "AND (:supplierId IS NULL OR p.supplier.id = :supplierId) " +
           "AND (:status IS NULL OR p.status = :status) " +
           "AND (:startDate IS NULL OR p.invoiceDate >= :startDate) " +
           "AND (:endDate IS NULL OR p.invoiceDate <= :endDate) " +
           "AND p.deletedAt IS NULL " +
           "ORDER BY p.invoiceDate DESC, p.createdAt DESC")
    Page<Purchase> searchPurchases(
            @Param("storeId") UUID storeId,
            @Param("supplierId") UUID supplierId,
            @Param("status") String status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );
}
