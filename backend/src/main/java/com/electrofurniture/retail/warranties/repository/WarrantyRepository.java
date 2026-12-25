package com.electrofurniture.retail.warranties.repository;

import com.electrofurniture.retail.warranties.entity.Warranty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WarrantyRepository extends JpaRepository<Warranty, UUID> {

    @Query("SELECT w FROM Warranty w WHERE w.serialNumber.id = :serialNumberId")
    Optional<Warranty> findBySerialNumberId(@Param("serialNumberId") UUID serialNumberId);

    @Query("SELECT w FROM Warranty w WHERE w.serialNumber.serialNumber = :serialNumber")
    Optional<Warranty> findBySerialNumberString(@Param("serialNumber") String serialNumber);

    @Query("SELECT w FROM Warranty w WHERE w.customer.id = :customerId ORDER BY w.createdAt DESC")
    List<Warranty> findByCustomerId(@Param("customerId") UUID customerId);

    @Query("SELECT w FROM Warranty w WHERE w.sale.id = :saleId")
    List<Warranty> findBySaleId(@Param("saleId") UUID saleId);

    @Query("SELECT w FROM Warranty w WHERE w.product.store.id = :storeId " +
           "AND (:customerId IS NULL OR w.customer.id = :customerId) " +
           "AND (:status IS NULL OR w.status = :status) " +
           "ORDER BY w.createdAt DESC")
    Page<Warranty> searchWarranties(
            @Param("storeId") UUID storeId,
            @Param("customerId") UUID customerId,
            @Param("status") String status,
            Pageable pageable
    );
}
