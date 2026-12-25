package com.electrofurniture.retail.approvals.controller;

import com.electrofurniture.retail.approvals.dto.ApprovalDtos.*;
import com.electrofurniture.retail.approvals.service.ApprovalService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@Tag(name = "Approvals Management", description = "Discounts, stock adjustments, and price change approvals")
public class ApprovalController {

    private final ApprovalService approvalService;

    @PostMapping
    @Operation(summary = "Submit a new approval request")
    public ResponseEntity<ApprovalResponse> createRequest(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateApprovalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(approvalService.createRequest(user.getStoreId(), request, user));
    }

    @GetMapping
    @Operation(summary = "List approval requests (filterable by status)")
    public ResponseEntity<Page<ApprovalResponse>> listRequests(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(approvalService.listRequests(user.getStoreId(), status, pageable));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get count of pending approvals for badge notifications")
    public ResponseEntity<ApprovalSummaryResponse> getSummary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(approvalService.getSummary(user.getStoreId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get approval request by ID")
    public ResponseEntity<ApprovalResponse> getRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(approvalService.getRequest(user.getStoreId(), id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a pending request (Owner / Manager)")
    public ResponseEntity<ApprovalResponse> approveRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(approvalService.approveRequest(user.getStoreId(), id, user));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a pending request with reason (Owner / Manager)")
    public ResponseEntity<ApprovalResponse> rejectRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody(required = false) RejectApprovalRequest request) {
        return ResponseEntity.ok(approvalService.rejectRequest(user.getStoreId(), id, request, user));
    }
}
