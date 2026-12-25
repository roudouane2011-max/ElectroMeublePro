package com.electrofurniture.retail.stores.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "stores")
@Getter @Setter @NoArgsConstructor
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(length = 50)
    private String phone;

    @Column(name = "tax_id", length = 100)
    private String taxId;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> settings = Map.of();

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "is_main_branch", nullable = false)
    private boolean mainBranch = true;

    @Column(name = "branch_code", length = 50)
    private String branchCode;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}