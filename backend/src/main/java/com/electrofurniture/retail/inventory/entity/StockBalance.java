package com.electrofurniture.retail.inventory.entity;

import com.electrofurniture.retail.products.entity.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_balances",
       uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "warehouse_id", "location_id"}))
@Getter @Setter @NoArgsConstructor
public class StockBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Warehouse warehouse;

    @Column(name = "warehouse_id", insertable = false, updatable = false)
    private UUID warehouseId;
    public String getProductSku() { return product != null ? product.getSku() : null; }
    public String getProductNameAr() { return product != null ? product.getNameAr() : null; }
    public String getWarehouseName() { return warehouse != null ? warehouse.getName() : null; }

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "quantity_physical", nullable = false)
    private int quantityPhysical = 0;

    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved = 0;

    @Column(name = "quantity_available", nullable = false)
    private int quantityAvailable = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public void recalculateAvailable() {
        this.quantityAvailable = this.quantityPhysical - this.quantityReserved;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
