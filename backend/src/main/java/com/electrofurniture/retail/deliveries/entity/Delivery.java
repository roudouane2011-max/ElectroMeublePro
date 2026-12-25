package com.electrofurniture.retail.deliveries.entity;

import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "deliveries")
@Getter @Setter @NoArgsConstructor
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    @JsonIgnore
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    @JsonIgnore
    private Sale sale;

    @Column(name = "sale_id", insertable = false, updatable = false)
    private UUID saleId;

    public String getSaleInvoiceNumber() {
        return sale != null ? sale.getInvoiceNumber() : null;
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

    @Column(name = "delivery_number", length = 50, unique = true)
    private String deliveryNumber;

    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String customerAddress;

    @Column(name = "customer_phone", length = 50)
    private String customerPhone;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "driver_name", length = 200)
    private String driverName;

    @Column(length = 200)
    private String vehicle;

    @Column(name = "delivery_fee", nullable = false, precision = 19, scale = 4)
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false, length = 30)
    private String status = "PENDING"; // PENDING, PREPARING, READY, OUT_FOR_DELIVERY, DELIVERED, FAILED, CANCELLED

    @Column(name = "recipient_name", length = 200)
    private String recipientName;

    @Column(name = "recipient_signature_url", columnDefinition = "TEXT")
    private String recipientSignatureUrl;

    @Column(name = "proof_photo_url", columnDefinition = "TEXT")
    private String proofPhotoUrl;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @JsonIgnore
    private User createdBy;

    public String getCreatedByUsername() {
        return createdBy != null ? createdBy.getUsername() : null;
    }

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryStatusHistory> statusHistory = new ArrayList<>();
}
