package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CreditDashboardStatsItem {
    private long activeContractsCount;
    private BigDecimal totalOutstandingBalance = BigDecimal.ZERO;
    private long dueTodayCount;
    private long dueThisWeekCount;
    private long overdueCount;
    private long completedContractsCount;

    public CreditDashboardStatsItem() {}

    public long getActiveContractsCount() { return activeContractsCount; }
    public void setActiveContractsCount(long activeContractsCount) { this.activeContractsCount = activeContractsCount; }

    public BigDecimal getTotalOutstandingBalance() {
        return totalOutstandingBalance != null ? totalOutstandingBalance : BigDecimal.ZERO;
    }
    public void setTotalOutstandingBalance(BigDecimal totalOutstandingBalance) {
        this.totalOutstandingBalance = totalOutstandingBalance;
    }

    public long getDueTodayCount() { return dueTodayCount; }
    public void setDueTodayCount(long dueTodayCount) { this.dueTodayCount = dueTodayCount; }

    public long getDueThisWeekCount() { return dueThisWeekCount; }
    public void setDueThisWeekCount(long dueThisWeekCount) { this.dueThisWeekCount = dueThisWeekCount; }

    public long getOverdueCount() { return overdueCount; }
    public void setOverdueCount(long overdueCount) { this.overdueCount = overdueCount; }

    public long getCompletedContractsCount() { return completedContractsCount; }
    public void setCompletedContractsCount(long completedContractsCount) { this.completedContractsCount = completedContractsCount; }
}
