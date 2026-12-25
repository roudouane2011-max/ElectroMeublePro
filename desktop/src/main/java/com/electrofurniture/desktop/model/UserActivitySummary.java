package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class UserActivitySummary {

    private UUID userId;
    private String username;
    private String fullName;
    private String phone;
    private boolean active;
    private List<String> roles = new ArrayList<>();
    private Instant createdAt;
    private Instant lastLogin;

    // Sales statistics
    private long totalSalesCount;
    private BigDecimal totalSalesAmount = BigDecimal.ZERO;

    // Stock / Warehouse statistics
    private long totalStockMovements;
    private long stockEntriesCount;
    private long stockExitsCount;

    // Credit / Installments statistics
    private long totalCreditContracts;
    private BigDecimal totalCreditFinancedAmount = BigDecimal.ZERO;

    // Recent Audit Log actions
    private List<RecentActivityItem> recentActivities = new ArrayList<>();

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getLastLogin() { return lastLogin; }
    public void setLastLogin(Instant lastLogin) { this.lastLogin = lastLogin; }

    public long getTotalSalesCount() { return totalSalesCount; }
    public void setTotalSalesCount(long totalSalesCount) { this.totalSalesCount = totalSalesCount; }

    public BigDecimal getTotalSalesAmount() { return totalSalesAmount; }
    public void setTotalSalesAmount(BigDecimal totalSalesAmount) { this.totalSalesAmount = totalSalesAmount; }

    public long getTotalStockMovements() { return totalStockMovements; }
    public void setTotalStockMovements(long totalStockMovements) { this.totalStockMovements = totalStockMovements; }

    public long getStockEntriesCount() { return stockEntriesCount; }
    public void setStockEntriesCount(long stockEntriesCount) { this.stockEntriesCount = stockEntriesCount; }

    public long getStockExitsCount() { return stockExitsCount; }
    public void setStockExitsCount(long stockExitsCount) { this.stockExitsCount = stockExitsCount; }

    public long getTotalCreditContracts() { return totalCreditContracts; }
    public void setTotalCreditContracts(long totalCreditContracts) { this.totalCreditContracts = totalCreditContracts; }

    public BigDecimal getTotalCreditFinancedAmount() { return totalCreditFinancedAmount; }
    public void setTotalCreditFinancedAmount(BigDecimal totalCreditFinancedAmount) { this.totalCreditFinancedAmount = totalCreditFinancedAmount; }

    public List<RecentActivityItem> getRecentActivities() { return recentActivities; }
    public void setRecentActivities(List<RecentActivityItem> recentActivities) { this.recentActivities = recentActivities; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RecentActivityItem {
        private Instant timestamp;
        private String action;
        private String actionArabic;
        private String entityType;
        private String details;

        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }

        public String getActionArabic() { return actionArabic; }
        public void setActionArabic(String actionArabic) { this.actionArabic = actionArabic; }

        public String getEntityType() { return entityType; }
        public void setEntityType(String entityType) { this.entityType = entityType; }

        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }
}
