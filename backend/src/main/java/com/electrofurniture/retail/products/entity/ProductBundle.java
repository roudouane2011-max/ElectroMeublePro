package com.electrofurniture.retail.products.entity;

import com.electrofurniture.retail.stores.entity.Store;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "product_bundles")
@Getter @Setter @NoArgsConstructor
public class ProductBundle {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @Column(name = "name_ar", nullable = false, length = 300)
    private String nameAr;

    @Column(name = "name_fr", length = 300)
    private String nameFr;

    @Column(name = "bundle_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal bundlePrice = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "bundle", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductBundleItem> items = new ArrayList<>();
}
