package com.electrofurniture.retail.sales.entity;

import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "sale_items")
@Getter @Setter @NoArgsConstructor
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    @JsonIgnore
    private Sale sale;

    @Column(name = "sale_id", insertable = false, updatable = false)
    private UUID saleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    public UUID getProductId() {
        return product != null ? product.getId() : productId;
    }

    public String getProductSku() {
        return product != null ? product.getSku() : null;
    }

    public String getProductNameAr() {
        return product != null ? product.getNameAr() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serial_number_id")
    @JsonIgnore
    private ProductSerialNumber serialNumber;

    @Column(name = "serial_number_id", insertable = false, updatable = false)
    private UUID serialNumberId;

    public String getSerialNumberValue() {
        return serialNumber != null ? serialNumber.getSerialNumber() : null;
    }

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "sale_price_snapshot", nullable = false, precision = 19, scale = 4)
    private BigDecimal salePriceSnapshot;

    @Column(name = "purchase_cost_snapshot", nullable = false, precision = 19, scale = 4)
    private BigDecimal purchaseCostSnapshot;

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal;
}
