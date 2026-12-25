package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InstallmentItem {
    private UUID id;
    private int installmentNumber;
    private LocalDate dueDate;
    private BigDecimal amountDue = BigDecimal.ZERO;
    private BigDecimal amountPaid = BigDecimal.ZERO;
    private String status; // DUE, PAID, PARTIAL, OVERDUE, CANCELLED
    private LocalDate paidAt;

    public InstallmentItem() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public int getInstallmentNumber() { return installmentNumber; }
    public void setInstallmentNumber(int installmentNumber) { this.installmentNumber = installmentNumber; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public BigDecimal getAmountDue() { return amountDue != null ? amountDue : BigDecimal.ZERO; }
    public void setAmountDue(BigDecimal amountDue) { this.amountDue = amountDue; }

    public BigDecimal getAmountPaid() { return amountPaid != null ? amountPaid : BigDecimal.ZERO; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }

    public BigDecimal getRemaining() {
        return getAmountDue().subtract(getAmountPaid()).max(BigDecimal.ZERO);
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDate paidAt) { this.paidAt = paidAt; }
}
