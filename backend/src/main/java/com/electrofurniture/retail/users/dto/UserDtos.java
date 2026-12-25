package com.electrofurniture.retail.users.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public class UserDtos {

    @Data
    public static class CreateUserRequest {
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50)
        private String username;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100)
        private String password;

        @NotBlank(message = "Full name is required")
        private String fullName;

        private String phone;
        private String email;

        @NotEmpty(message = "At least one role is required")
        private Set<String> roles;

        private Set<String> permissions;
    }

    @Data
    public static class UpdateUserRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        private String phone;
        private String email;
        private Boolean active;
        private Set<String> roles;
        private Set<String> permissions;
    }

    @Data
    @Builder
    public static class UserResponse {
        private UUID id;
        private UUID storeId;
        private String username;
        private String fullName;
        private String email;
        private String phone;
        private boolean active;
        private Set<String> roles;
        private Set<String> permissions;
        private Instant lastLogin;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class RoleResponse {
        private UUID id;
        private String name;
        private String description;
        private boolean system;
        private Set<String> permissions;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank(message = "Current password is required")
        private String currentPassword;

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String newPassword;
    }

    @Data
    public static class ResetPasswordRequest {
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String newPassword;
    }

    @Data
    @Builder
    public static class UserActivitySummary {
        private UUID userId;
        private String username;
        private String fullName;
        private String phone;
        private String email;
        private boolean active;
        private Set<String> roles;
        private Instant createdAt;
        private Instant lastLogin;

        // Sales metrics
        private long totalSalesCount;
        private java.math.BigDecimal totalSalesAmount;

        // Stock / Warehouse metrics
        private long stockMovementsCount;
        private long stockEntriesCount;
        private long stockExitsCount;

        // Installment / Credit metrics
        private long creditContractsCount;
        private java.math.BigDecimal totalCreditFinancedAmount;

        // Recent activity feed
        private java.util.List<RecentActivityItem> recentActivities;
    }

    @Data
    @Builder
    public static class RecentActivityItem {
        private String action;
        private String actionArabic;
        private String entityType;
        private String details;
        private Instant timestamp;
    }
}
