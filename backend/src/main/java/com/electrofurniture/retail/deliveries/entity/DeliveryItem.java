package com.electrofurniture.retail.deliveries.entity;

import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.sales.entity.SaleItem;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "delivery_items")
@Getter @Setter @NoArgsConstructor
public class DeliveryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_id", nullable = false)
    @JsonIgnore
    private Delivery delivery;

    @Column(name = "delivery_id", insertable = false, updatable = false)
    private UUID deliveryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_item_id", nullable = false)
    @JsonIgnore
    private SaleItem saleItem;

    @Column(name = "sale_item_id", insertable = false, updatable = false)
    private UUID saleItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    public String getProductName() {
        return product != null ? (product.getNameFr() != null ? product.getNameFr() : product.getNameAr()) : null;
    }

    public String getProductSku() {
        return product != null ? product.getSku() : null;
    }

    @Column(nullable = false)
    private Integer quantity;
}
