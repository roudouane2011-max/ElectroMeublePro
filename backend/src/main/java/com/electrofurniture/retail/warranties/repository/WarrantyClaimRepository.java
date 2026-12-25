package com.electrofurniture.retail.warranties.repository;

import com.electrofurniture.retail.warranties.entity.WarrantyClaim;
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
public interface WarrantyClaimRepository extends JpaRepository<WarrantyClaim, UUID> {

    @Query("SELECT c FROM WarrantyClaim c WHERE c.warranty.id = :warrantyId ORDER BY c.claimDate DESC")
    List<WarrantyClaim> findByWarrantyId(@Param("warrantyId") UUID warrantyId);

    Optional<WarrantyClaim> findByClaimNumber(String claimNumber);

    @Query("SELECT c FROM WarrantyClaim c WHERE c.warranty.product.store.id = :storeId " +
           "AND (:status IS NULL OR c.status = :status) " +
           "ORDER BY c.claimDate DESC, c.createdAt DESC")
    Page<WarrantyClaim> searchClaims(
            @Param("storeId") UUID storeId,
            @Param("status") String status,
            Pageable pageable
    );
}
