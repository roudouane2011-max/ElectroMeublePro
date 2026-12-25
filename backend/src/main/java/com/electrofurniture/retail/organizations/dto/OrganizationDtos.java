package com.electrofurniture.retail.organizations.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class OrganizationDtos {

    @Data
    public static class CreateBranchRequest {
        @NotBlank
        private String name;
        private String phone;
        private String address;
        private String branchCode;
    }

    @Data
    public static class SwitchStoreRequest {
        private UUID storeId;
    }

    @Data @Builder
    public static class OrganizationResponse {
        private UUID id;
        private String name;
        private UUID ownerUserId;
        private String phone;
        private String email;
        private List<BranchResponse> branches;
    }

    @Data @Builder
    public static class BranchResponse {
        private UUID id;
        private String name;
        private String phone;
        private String address;
        private String branchCode;
        private boolean isMainBranch;
        private boolean isActive;
        private Instant createdAt;
        private long userCount;
    }
}