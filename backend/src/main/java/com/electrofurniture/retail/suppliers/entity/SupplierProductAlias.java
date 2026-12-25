package com.electrofurniture.retail.suppliers.entity;

import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "supplier_product_aliases",
       uniqueConstraints = @UniqueConstraint(columnNames = {"supplier_id", "supplier_reference"}))
@Getter @Setter @NoArgsConstructor
public class SupplierProductAlias {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    @JsonIgnore
    private Supplier supplier;

    @Column(name = "supplier_id", insertable = false, updatable = false)
    private UUID supplierId;

    @Column(name = "supplier_reference", nullable = false, length = 300)
    private String supplierReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    public String getProductSku() {
        return product != null ? product.getSku() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();
}
