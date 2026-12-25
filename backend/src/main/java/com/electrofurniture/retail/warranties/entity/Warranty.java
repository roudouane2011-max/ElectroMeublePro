package com.electrofurniture.retail.warranties.entity;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.sales.entity.Sale;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "warranties")
@Getter @Setter @NoArgsConstructor
public class Warranty {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serial_number_id")
    @JsonIgnore
    private ProductSerialNumber serialNumber;

    @Column(name = "serial_number_id", insertable = false, updatable = false)
    private UUID serialNumberId;

    public String getSerialNumberValue() {
        return serialNumber != null ? serialNumber.getSerialNumber() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    @JsonIgnore
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private UUID customerId;

    public String getCustomerName() {
        return customer != null ? customer.getName() : null;
    }

    public String getCustomerPhone() {
        return customer != null ? customer.getPhone1() : null;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id")
    @JsonIgnore
    private Sale sale;

    @Column(name = "sale_id", insertable = false, updatable = false)
    private UUID saleId;

    public String getSaleInvoiceNumber() {
        return sale != null ? sale.getInvoiceNumber() : null;
    }

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate = LocalDate.now();

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "duration_months", nullable = false)
    private Integer durationMonths;

    @Column(columnDefinition = "TEXT")
    private String terms;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE"; // ACTIVE, EXPIRED, CLAIMED, CANCELLED

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "warranty", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WarrantyClaim> claims = new ArrayList<>();
}
