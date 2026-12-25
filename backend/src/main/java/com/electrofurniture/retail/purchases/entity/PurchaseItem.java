package com.electrofurniture.retail.purchases.entity;

import com.electrofurniture.retail.inventory.entity.Warehouse;
import com.electrofurniture.retail.products.entity.Product;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "purchase_items")
@Getter @Setter @NoArgsConstructor
public class PurchaseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    @JsonIgnore
    private Purchase purchase;

    @Column(name = "purchase_id", insertable = false, updatable = false)
    private UUID purchaseId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    public UUID getProductId() {
        return product != null ? product.getId() : productId;
    }

    public String getProductName() {
        return product != null ? (product.getNameFr() != null ? product.getNameFr() : product.getNameAr()) : null;
    }

    public String getProductSku() {
        return product != null ? product.getSku() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    @JsonIgnore
    private Warehouse warehouse;

    @Column(name = "warehouse_id", insertable = false, updatable = false)
    private UUID warehouseId;

    public UUID getWarehouseId() {
        return warehouse != null ? warehouse.getId() : warehouseId;
    }

    public String getWarehouseName() {
        return warehouse != null ? warehouse.getName() : null;
    }

    @Column(name = "location_id")
    private UUID locationId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    @Column(name = "landed_cost_share", nullable = false, precision = 19, scale = 4)
    private BigDecimal landedCostShare = BigDecimal.ZERO;

    @Column(name = "purchase_cost_snapshot", nullable = false, precision = 19, scale = 4)
    private BigDecimal purchaseCostSnapshot = BigDecimal.ZERO;
}
