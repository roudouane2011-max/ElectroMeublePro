package com.electrofurniture.retail.customers.dto;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

public class CustomerDocumentDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UploadDocumentRequest {
        private String documentType;
        private String fileName;
        private String filePath;
        private Long fileSizeBytes;
        private UUID contractId;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CustomerDocumentResponse {
        private UUID id;
        private UUID customerId;
        private UUID contractId;
        private String documentType;
        private String fileName;
        private String filePath;
        private Long fileSizeBytes;
        private String status;
        private String notes;
        private String uploadedByUsername;
        private Instant createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreditChecklistStatus {
        private int completionPercentage;
        private boolean personalInfoComplete;
        private boolean identityDocumentUploaded;
        private boolean incomeProofUploaded;
        private boolean guarantorProvided;
        private boolean contractSigned;
        private String overallStatus; // COMPLETE, MISSING_REQUIRED, OPTIONAL_PENDING
    }
}
