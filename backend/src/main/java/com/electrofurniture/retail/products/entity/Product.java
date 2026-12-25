package com.electrofurniture.retail.products.entity;

import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.users.entity.User;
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
@Table(name = "products")
@Getter @Setter @NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "category_id", insertable = false, updatable = false)
    private UUID categoryId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Column(name = "brand_id", insertable = false, updatable = false)
    private UUID brandId;

    @Column(nullable = false, length = 100)
    private String sku;

    @Column(length = 100)
    private String barcode;

    @Column(name = "name_ar", nullable = false, length = 300)
    private String nameAr;

    @Column(name = "name_fr", length = 300)
    private String nameFr;

    @Column(name = "name_en", length = 300)
    private String nameEn;

    @Column(length = 200)
    private String model;

    @Column(name = "product_type", nullable = false, length = 50)
    private String productType = "OTHER";

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "description_fr", columnDefinition = "TEXT")
    private String descriptionFr;

    @Column(name = "purchase_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal purchasePrice = BigDecimal.ZERO;

    @Column(name = "retail_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal retailPrice = BigDecimal.ZERO;

    @Column(name = "wholesale_price", precision = 19, scale = 4)
    private BigDecimal wholesalePrice;

    @Column(name = "discount_price", precision = 19, scale = 4)
    private BigDecimal discountPrice;

    @Column(name = "promo_start")
    private Instant promoStart;

    @Column(name = "promo_end")
    private Instant promoEnd;

    @Column(name = "promo_active", nullable = false)
    private boolean promoActive = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promo_created_by")
    private User promoCreatedByUser;

    @Column(name = "promo_review_needed", nullable = false)
    private boolean promoReviewNeeded = false;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(nullable = false, length = 50)
    private String unit = "UNIT";

    @Column(name = "weight_kg", precision = 10, scale = 3)
    private BigDecimal weightKg;

    @Column(name = "length_cm", precision = 10, scale = 2)
    private BigDecimal lengthCm;

    @Column(name = "width_cm", precision = 10, scale = 2)
    private BigDecimal widthCm;

    @Column(name = "height_cm", precision = 10, scale = 2)
    private BigDecimal heightCm;

    @Column(length = 100)
    private String color;

    @Column(length = 200)
    private String material;

    @Column(name = "num_pieces")
    private Integer numPieces;

    @Column(name = "design_group", length = 200)
    private String designGroup;

    @Column(name = "custom_order", nullable = false)
    private boolean customOrder = false;

    @Column(name = "assembly_cost", precision = 19, scale = 4)
    private BigDecimal assemblyCost;

    @Column(name = "delivery_cost", precision = 19, scale = 4)
    private BigDecimal deliveryCost;

    @Column(name = "has_serial_number", nullable = false)
    private boolean hasSerialNumber = false;

    @Column(name = "warranty_months", nullable = false)
    private int warrantyMonths = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdByUser;

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedByUser;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ProductImage> images = new ArrayList<>();

    public boolean isPromotionValid() {
        return isPromotionValid(Instant.now());
    }

    public boolean isPromotionValid(Instant at) {
        if (!promoActive || discountPrice == null || discountPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        if (promoStart != null && at.isBefore(promoStart)) {
            return false;
        }
        if (promoEnd != null && at.isAfter(promoEnd)) {
            return false;
        }
        return true;
    }

    public BigDecimal getEffectivePrice() {
        return getEffectivePrice(Instant.now());
    }

    public BigDecimal getEffectivePrice(Instant at) {
        if (isPromotionValid(at)) {
            return discountPrice;
        }
        return retailPrice != null ? retailPrice : BigDecimal.ZERO;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
