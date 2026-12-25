package com.electrofurniture.retail.returns.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "return_items")
@Getter @Setter @NoArgsConstructor
public class SaleReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_id", nullable = false)
    @JsonIgnore
    private SaleReturn saleReturn;

    @Column(name = "sale_item_id", nullable = false)
    private UUID saleItemId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "serial_number_id")
    private UUID serialNumberId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal;

    @Column(name = "condition", nullable = false, length = 30)
    private String condition = "GOOD";
}