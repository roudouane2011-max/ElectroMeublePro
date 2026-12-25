package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.CreditAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CreditAuditLogRepository extends JpaRepository<CreditAuditLog, UUID> {
    Page<CreditAuditLog> findByStoreIdOrderByCreatedAtDesc(UUID storeId, Pageable pageable);
    List<CreditAuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, UUID entityId);
}
