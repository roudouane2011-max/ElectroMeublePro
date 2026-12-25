package com.electrofurniture.retail.audit.service;

import com.electrofurniture.retail.audit.entity.AuditLog;
import com.electrofurniture.retail.audit.repository.AuditLogRepository;
import com.electrofurniture.retail.users.entity.User;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Audit logging service. Uses REQUIRES_NEW propagation so that audit logs
 * are always written even if the main transaction rolls back (for failed ops).
 * For successful operation logs, call within the same transaction is fine.
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID storeId, User user, String action, String entityType,
                    UUID entityId, String oldValue, String newValue) {
        AuditLog log = new AuditLog();
        log.setStoreId(storeId);
        if (user != null) {
            log.setUserId(user.getId());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        auditLogRepository.save(log);
    }

    @PreAuthorize("hasAuthority('AUDIT_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<AuditLog> getStoreLogs(UUID storeId, Pageable pageable) {
        return auditLogRepository.findByStoreIdOrderByCreatedAtDesc(storeId, pageable);
    }

    @PreAuthorize("hasAuthority('AUDIT_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<AuditLog> searchLogs(UUID storeId, String action, String entityType,
                                     UUID userId, Instant startDate, Instant endDate,
                                     Pageable pageable) {
        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("storeId"), storeId));

            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), entityType));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return auditLogRepository.findAll(spec, pageable);
    }

    @PreAuthorize("hasAuthority('AUDIT_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<AuditLog> getEntityLogs(String entityType, UUID entityId, Pageable pageable) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId, pageable);
    }
}
