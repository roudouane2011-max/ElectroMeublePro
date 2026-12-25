package com.electrofurniture.retail.products.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_serial_numbers")
@Getter @Setter @NoArgsConstructor
public class ProductSerialNumber {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    @Column(name = "serial_number", nullable = false, unique = true, length = 200)
    private String serialNumber;

    @Column(name = "serial_status", nullable = false, length = 30)
    private String serialStatus = "IN_STOCK";

    @Column(name = "purchase_item_id")
    private UUID purchaseItemId;

    @Column(name = "sale_item_id")
    private UUID saleItemId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "sold_at")
    private Instant soldAt;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();
}
