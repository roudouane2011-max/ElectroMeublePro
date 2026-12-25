package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerItem {

    private UUID id;
    private UUID storeId;
    private String name;
    private String phone1;
    private String phone2;
    private String address;
    private String city;
    private String notes;

    @JsonProperty("creditLimit")
    private BigDecimal creditLimit;

    @JsonProperty("creditBalance")
    private BigDecimal creditBalance;

    private Instant createdAt;

    // Extended fields
    private String customerType;
    private String wilaya;
    private String municipality;
    private String email;
    private String idDocumentType;
    private String idDocumentNumber;
    private String profession;
    private String employer;
    private BigDecimal monthlyIncome;
    private Integer creditFileCompletionPct;

    public CustomerItem() {}

    public CustomerItem(UUID id, String name, String phone1) {
        this.id = id;
        this.name = name;
        this.phone1 = phone1;
    }

    // ── Getters ──
    public UUID getId() { return id; }
    public UUID getStoreId() { return storeId; }
    public String getName() { return name; }
    public String getPhone1() { return phone1; }
    public String getPhone2() { return phone2; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getNotes() { return notes; }
    public BigDecimal getCreditLimit() { return creditLimit; }
    public BigDecimal getCreditBalance() { return creditBalance; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCustomerType() { return customerType; }
    public String getWilaya() { return wilaya; }
    public String getMunicipality() { return municipality; }
    public String getEmail() { return email; }
    public String getIdDocumentType() { return idDocumentType; }
    public String getIdDocumentNumber() { return idDocumentNumber; }
    public String getProfession() { return profession; }
    public String getEmployer() { return employer; }
    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public Integer getCreditFileCompletionPct() { return creditFileCompletionPct; }

    // ── Setters ──
    public void setId(UUID id) { this.id = id; }
    public void setStoreId(UUID storeId) { this.storeId = storeId; }
    public void setName(String name) { this.name = name; }
    public void setPhone1(String phone1) { this.phone1 = phone1; }
    public void setPhone2(String phone2) { this.phone2 = phone2; }
    public void setAddress(String address) { this.address = address; }
    public void setCity(String city) { this.city = city; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setCreditLimit(BigDecimal creditLimit) { this.creditLimit = creditLimit; }
    public void setCreditBalance(BigDecimal creditBalance) { this.creditBalance = creditBalance; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setCustomerType(String customerType) { this.customerType = customerType; }
    public void setWilaya(String wilaya) { this.wilaya = wilaya; }
    public void setMunicipality(String municipality) { this.municipality = municipality; }
    public void setEmail(String email) { this.email = email; }
    public void setIdDocumentType(String idDocumentType) { this.idDocumentType = idDocumentType; }
    public void setIdDocumentNumber(String idDocumentNumber) { this.idDocumentNumber = idDocumentNumber; }
    public void setProfession(String profession) { this.profession = profession; }
    public void setEmployer(String employer) { this.employer = employer; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }
    public void setCreditFileCompletionPct(Integer creditFileCompletionPct) { this.creditFileCompletionPct = creditFileCompletionPct; }

    @Override
    public String toString() {
        if (name == null) return "";
        return phone1 != null && !phone1.isBlank() ? name + " (" + phone1 + ")" : name;
    }
}