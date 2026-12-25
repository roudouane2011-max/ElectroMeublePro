package com.electrofurniture.retail.approvals.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class ApprovalDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateApprovalRequest {
        @NotBlank(message = "Request type is required")
        private String requestType; // DISCOUNT, STOCK_ADJUSTMENT, PRICE_CHANGE, CREDIT_OVERRIDE

        private UUID referenceId;
        private BigDecimal amount;
        private String details;
        private String idempotencyKey;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RejectApprovalRequest {
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApprovalResponse {
        private UUID id;
        private UUID storeId;
        private String requestType;
        private String status; // PENDING, APPROVED, REJECTED
        private UUID requestedById;
        private String requestedByName;
        private UUID approvedById;
        private String approvedByName;
        private UUID referenceId;
        private BigDecimal amount;
        private String details;
        private String rejectionReason;
        private Instant createdAt;
        private Instant decidedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApprovalSummaryResponse {
        private long pendingCount;
    }
}
