package com.electrofurniture.retail.customers.entity;

import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_documents")
@Getter @Setter @NoArgsConstructor
public class CustomerDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    @JsonIgnore
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private UUID customerId;

    @Column(name = "contract_id")
    private UUID contractId;

    @Column(name = "document_type", nullable = false, length = 50)
    private String documentType; // IDENTITY, INCOME_PROOF, GUARANTOR_ID, SIGNED_CONTRACT, PAYMENT_PROOF, OTHER

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(nullable = false, length = 30)
    private String status = "VERIFIED"; // PENDING, VERIFIED, REJECTED

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    @JsonIgnore
    private User uploadedBy;

    public String getUploadedByUsername() {
        return uploadedBy != null ? uploadedBy.getUsername() : null;
    }

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();
}
