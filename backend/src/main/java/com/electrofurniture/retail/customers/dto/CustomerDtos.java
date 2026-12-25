package com.electrofurniture.retail.customers.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class CustomerDtos {

    @Data
    public static class CreateCustomerRequest {
        @NotBlank
        private String name;
        private String phone1;
        private String phone2;
        private String address;
        private String city;
        private String notes;
        private BigDecimal creditLimit;

        // Extended credit file fields (Fix B6)
        private String customerType;      // CLIENT_COMPTANT | CLIENT_CREDIT | CLIENT_FACILITES
        private String wilaya;
        private String municipality;
        private String email;
        private String idDocumentType;
        private String idDocumentNumber;
        private String profession;
        private String employer;
        private BigDecimal monthlyIncome;
    }

    @Data
    public static class UpdateCustomerRequest {
        @NotBlank
        private String name;
        private String phone1;
        private String phone2;
        private String address;
        private String city;
        private String notes;
        private BigDecimal creditLimit;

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
    }

    @Data
    @Builder
    public static class CustomerResponse {
        private UUID id;
        private UUID storeId;
        private String name;
        private String phone1;
        private String phone2;
        private String address;
        private String city;
        private String notes;
        private BigDecimal creditLimit;
        private BigDecimal creditBalance;
        private Instant createdAt;

        // Extended fields for POS/Credit UI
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
    }

    @Data
    @Builder
    public static class CustomerTransactionResponse {
        private UUID id;
        private UUID customerId;
        private String transactionType;
        private BigDecimal amount;
        private String reference;
        private UUID referenceId;
        private String note;
        private String createdByUsername;
        private Instant createdAt;
    }
}