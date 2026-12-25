package com.electrofurniture.retail.approvals.service;

import com.electrofurniture.retail.approvals.dto.ApprovalDtos.*;
import com.electrofurniture.retail.approvals.entity.ApprovalRequest;
import com.electrofurniture.retail.approvals.repository.ApprovalRequestRepository;
import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprovalService {

    private final ApprovalRequestRepository approvalRepository;
    private final StoreRepository storeRepository;
    private final AuditService auditService;

    @Transactional
    public ApprovalResponse createRequest(UUID storeId, CreateApprovalRequest request, User currentUser) {
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            Optional<ApprovalRequest> existing = approvalRepository.findByIdempotencyKey(request.getIdempotencyKey().trim());
            if (existing.isPresent()) {
                log.info("Idempotent hit for approval request with key {}", request.getIdempotencyKey());
                return toResponse(existing.get());
            }
        }

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        ApprovalRequest approval = new ApprovalRequest();
        approval.setStore(store);
        approval.setRequestType(request.getRequestType().trim().toUpperCase());
        approval.setStatus("PENDING");
        approval.setRequestedBy(currentUser);
        approval.setReferenceId(request.getReferenceId());
        approval.setAmount(request.getAmount());
        approval.setDetails(request.getDetails());
        approval.setIdempotencyKey(request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()
                ? request.getIdempotencyKey().trim() : null);

        ApprovalRequest saved = approvalRepository.save(approval);

        auditService.log(storeId, currentUser, "APPROVAL_REQUESTED", "APPROVAL", saved.getId(),
                null, "Type: " + saved.getRequestType() + ", Amount: " + saved.getAmount());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ApprovalResponse> listRequests(UUID storeId, String status, Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return approvalRepository.findByStoreIdAndStatus(storeId, status.trim().toUpperCase(), pageable)
                    .map(this::toResponse);
        }
        return approvalRepository.findByStoreId(storeId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ApprovalSummaryResponse getSummary(UUID storeId) {
        return ApprovalSummaryResponse.builder()
                .pendingCount(approvalRepository.countPendingByStoreId(storeId))
                .build();
    }

    @Transactional(readOnly = true)
    public ApprovalResponse getRequest(UUID storeId, UUID id) {
        ApprovalRequest request = approvalRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalRequest", id));
        return toResponse(request);
    }

    @Transactional
    @PreAuthorize("hasAuthority('APPROVAL_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public ApprovalResponse approveRequest(UUID storeId, UUID id, User currentUser) {
        ApprovalRequest request = approvalRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalRequest", id));

        if ("APPROVED".equalsIgnoreCase(request.getStatus())) {
            log.info("Approval request {} was already approved (idempotent)", id);
            return toResponse(request);
        }
        if ("REJECTED".equalsIgnoreCase(request.getStatus())) {
            throw new BusinessException("INVALID_STATE", "Approval request has already been rejected");
        }

        request.setStatus("APPROVED");
        request.setApprovedBy(currentUser);
        request.setDecidedAt(Instant.now());

        ApprovalRequest saved = approvalRepository.save(request);

        auditService.log(storeId, currentUser, "APPROVAL_APPROVED", "APPROVAL", saved.getId(),
                "PENDING", "Type: " + saved.getRequestType());

        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('APPROVAL_MANAGE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public ApprovalResponse rejectRequest(UUID storeId, UUID id, RejectApprovalRequest req, User currentUser) {
        ApprovalRequest request = approvalRepository.findByIdAndStoreId(id, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalRequest", id));

        if ("REJECTED".equalsIgnoreCase(request.getStatus())) {
            log.info("Approval request {} was already rejected (idempotent)", id);
            return toResponse(request);
        }
        if ("APPROVED".equalsIgnoreCase(request.getStatus())) {
            throw new BusinessException("INVALID_STATE", "Approval request has already been approved");
        }

        request.setStatus("REJECTED");
        request.setApprovedBy(currentUser);
        request.setRejectionReason(req != null ? req.getReason() : null);
        request.setDecidedAt(Instant.now());

        ApprovalRequest saved = approvalRepository.save(request);

        auditService.log(storeId, currentUser, "APPROVAL_REJECTED", "APPROVAL", saved.getId(),
                "PENDING", "Reason: " + saved.getRejectionReason());

        return toResponse(saved);
    }

    private ApprovalResponse toResponse(ApprovalRequest a) {
        return ApprovalResponse.builder()
                .id(a.getId())
                .storeId(a.getStoreId())
                .requestType(a.getRequestType())
                .status(a.getStatus())
                .requestedById(a.getRequestedById())
                .requestedByName(a.getRequestedBy() != null ? a.getRequestedBy().getFullName() : null)
                .approvedById(a.getApprovedById())
                .approvedByName(a.getApprovedBy() != null ? a.getApprovedBy().getFullName() : null)
                .referenceId(a.getReferenceId())
                .amount(a.getAmount())
                .details(a.getDetails())
                .rejectionReason(a.getRejectionReason())
                .createdAt(a.getCreatedAt())
                .decidedAt(a.getDecidedAt())
                .build();
    }
}
