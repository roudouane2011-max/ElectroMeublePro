package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CreditContractItem {
    private UUID id;
    private String contractNumber;
    private UUID customerId;
    private String customerName;
    private String customerPhone;
    private UUID saleId;
    private String invoiceNumber;
    private String status; // ACTIVE, PARTIALLY_PAID, OVERDUE, SETTLED_EARLY, COMPLETED, CANCELLED
    private BigDecimal cashPrice = BigDecimal.ZERO;
    private String pricingRule = "PERCENTAGE_INCREASE";
    private BigDecimal increaseAmount = BigDecimal.ZERO;
    private BigDecimal installmentPrice = BigDecimal.ZERO;
    private BigDecimal downPayment = BigDecimal.ZERO;
    private BigDecimal financedAmount = BigDecimal.ZERO;
    private int numInstallments = 12;
    private String frequency = "MONTHLY";
    private LocalDate firstDueDate;
    private BigDecimal installmentAmount = BigDecimal.ZERO;
    private BigDecimal remainingBalance = BigDecimal.ZERO;
    private int creditFileCompletionPct = 0;
    private int gracePeriodDays = 3;
    private String notes;
    private List<InstallmentItem> schedule = new ArrayList<>();

    public CreditContractItem() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getContractNumber() { return contractNumber; }
    public void setContractNumber(String contractNumber) { this.contractNumber = contractNumber; }

    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public UUID getSaleId() { return saleId; }
    public void setSaleId(UUID saleId) { this.saleId = saleId; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getCashPrice() { return cashPrice != null ? cashPrice : BigDecimal.ZERO; }
    public void setCashPrice(BigDecimal cashPrice) { this.cashPrice = cashPrice; }

    public String getPricingRule() { return pricingRule; }
    public void setPricingRule(String pricingRule) { this.pricingRule = pricingRule; }

    public BigDecimal getIncreaseAmount() { return increaseAmount != null ? increaseAmount : BigDecimal.ZERO; }
    public void setIncreaseAmount(BigDecimal increaseAmount) { this.increaseAmount = increaseAmount; }

    public BigDecimal getInstallmentPrice() { return installmentPrice != null ? installmentPrice : BigDecimal.ZERO; }
    public void setInstallmentPrice(BigDecimal installmentPrice) { this.installmentPrice = installmentPrice; }

    public BigDecimal getDownPayment() { return downPayment != null ? downPayment : BigDecimal.ZERO; }
    public void setDownPayment(BigDecimal downPayment) { this.downPayment = downPayment; }

    public BigDecimal getFinancedAmount() { return financedAmount != null ? financedAmount : BigDecimal.ZERO; }
    public void setFinancedAmount(BigDecimal financedAmount) { this.financedAmount = financedAmount; }

    public int getNumInstallments() { return numInstallments; }
    public void setNumInstallments(int numInstallments) { this.numInstallments = numInstallments; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public LocalDate getFirstDueDate() { return firstDueDate; }
    public void setFirstDueDate(LocalDate firstDueDate) { this.firstDueDate = firstDueDate; }

    public BigDecimal getInstallmentAmount() { return installmentAmount != null ? installmentAmount : BigDecimal.ZERO; }
    public void setInstallmentAmount(BigDecimal installmentAmount) { this.installmentAmount = installmentAmount; }

    public BigDecimal getRemainingBalance() { return remainingBalance != null ? remainingBalance : BigDecimal.ZERO; }
    public void setRemainingBalance(BigDecimal remainingBalance) { this.remainingBalance = remainingBalance; }

    public int getCreditFileCompletionPct() { return creditFileCompletionPct; }
    public void setCreditFileCompletionPct(int creditFileCompletionPct) { this.creditFileCompletionPct = creditFileCompletionPct; }

    public int getGracePeriodDays() { return gracePeriodDays; }
    public void setGracePeriodDays(int gracePeriodDays) { this.gracePeriodDays = gracePeriodDays; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<InstallmentItem> getSchedule() { return schedule; }
    public void setSchedule(List<InstallmentItem> schedule) { this.schedule = schedule; }
}
