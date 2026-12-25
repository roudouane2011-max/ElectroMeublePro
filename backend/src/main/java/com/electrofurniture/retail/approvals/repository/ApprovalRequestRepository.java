package com.electrofurniture.retail.approvals.repository;

import com.electrofurniture.retail.approvals.entity.ApprovalRequest;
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
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, UUID> {

    Optional<ApprovalRequest> findByIdAndStoreId(UUID id, UUID storeId);

    Optional<ApprovalRequest> findByIdempotencyKey(String idempotencyKey);

    Page<ApprovalRequest> findByStoreIdAndStatus(UUID storeId, String status, Pageable pageable);

    Page<ApprovalRequest> findByStoreId(UUID storeId, Pageable pageable);

    @Query("SELECT COUNT(a) FROM ApprovalRequest a WHERE a.store.id = :storeId AND a.status = 'PENDING'")
    long countPendingByStoreId(@Param("storeId") UUID storeId);

    List<ApprovalRequest> findByStoreIdAndStatusOrderByCreatedAtDesc(UUID storeId, String status);
}
