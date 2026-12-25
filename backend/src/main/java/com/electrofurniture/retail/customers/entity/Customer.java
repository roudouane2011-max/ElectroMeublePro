package com.electrofurniture.retail.customers.entity;

import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "customers")
@Getter @Setter @NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    @JsonIgnore
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "customer_type", nullable = false, length = 30)
    private String customerType = "CLIENT_COMPTANT"; // CLIENT_COMPTANT, CLIENT_CREDIT, CLIENT_FACILITES

    @Column(length = 50)
    private String phone1;

    @Column(length = 50)
    private String phone2;

    @Column(length = 255)
    private String email;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(length = 100)
    private String wilaya;

    @Column(length = 100)
    private String municipality;

    @Column(length = 100)
    private String city;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    // Identity Documents
    @Column(name = "id_document_type", length = 50)
    private String idDocumentType; // NATIONAL_ID, DRIVING_LICENSE, PASSPORT

    @Column(name = "id_document_number", length = 100)
    private String idDocumentNumber;

    @Column(name = "id_document_expiry")
    private LocalDate idDocumentExpiry;

    @Column(name = "id_document_front_path", length = 500)
    private String idDocumentFrontPath;

    @Column(name = "id_document_back_path", length = 500)
    private String idDocumentBackPath;

    // Employment
    @Column(length = 150)
    private String profession;

    @Column(length = 150)
    private String employer;

    @Column(name = "employer_phone", length = 50)
    private String employerPhone;

    @Column(name = "monthly_income", precision = 19, scale = 4)
    private BigDecimal monthlyIncome;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "credit_limit", nullable = false, precision = 19, scale = 4)
    private BigDecimal creditLimit = BigDecimal.ZERO;

    @Column(name = "credit_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal creditBalance = BigDecimal.ZERO;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    @JsonIgnore
    private User deletedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;
}
