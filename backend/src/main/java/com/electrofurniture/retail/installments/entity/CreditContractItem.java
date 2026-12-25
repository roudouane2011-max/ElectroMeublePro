package com.electrofurniture.retail.installments.entity;

import com.electrofurniture.retail.products.entity.Product;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "credit_contract_items")
@Getter @Setter @NoArgsConstructor
public class CreditContractItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false)
    @JsonIgnore
    private CreditContract contract;

    @Column(name = "contract_id", insertable = false, updatable = false)
    private UUID contractId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private UUID productId;

    public String getProductNameAr() {
        return product != null ? product.getNameAr() : null;
    }

    public String getProductSku() {
        return product != null ? product.getSku() : null;
    }

    @Column(nullable = false)
    private int quantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "total_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalPrice;

    @Column(length = 255)
    private String notes;
}
