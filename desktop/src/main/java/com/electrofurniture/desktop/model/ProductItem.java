package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductItem {
    private UUID id;
    private String sku;
    private String barcode;
    private String nameAr;
    private String nameFr;
    private String productType;
    private BigDecimal retailPrice;
    private BigDecimal purchasePrice;
    private BigDecimal discountPrice;
    private Instant promoStart;
    private Instant promoEnd;
    private boolean promoActive;
    private boolean promoReviewNeeded;
    private boolean promotionValid;
    private BigDecimal effectivePrice;
    private boolean hasSerialNumber;
    private int warrantyMonths;
    private boolean active;
    private int stockAvailable;

    public ProductItem() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getNameAr() { return nameAr; }
    public void setNameAr(String nameAr) { this.nameAr = nameAr; }

    public String getNameFr() { return nameFr; }
    public void setNameFr(String nameFr) { this.nameFr = nameFr; }

    public String getDisplayName() {
        return nameAr != null && !nameAr.isBlank() ? nameAr : nameFr;
    }

    public String getProductType() { return productType; }
    public void setProductType(String productType) { this.productType = productType; }

    public BigDecimal getRetailPrice() { return retailPrice != null ? retailPrice : BigDecimal.ZERO; }
    public void setRetailPrice(BigDecimal retailPrice) { this.retailPrice = retailPrice; }

    public BigDecimal getPurchasePrice() { return purchasePrice != null ? purchasePrice : BigDecimal.ZERO; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }

    public BigDecimal getDiscountPrice() { return discountPrice; }
    public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }

    public Instant getPromoStart() { return promoStart; }
    public void setPromoStart(Instant promoStart) { this.promoStart = promoStart; }

    public Instant getPromoEnd() { return promoEnd; }
    public void setPromoEnd(Instant promoEnd) { this.promoEnd = promoEnd; }

    public boolean isPromoActive() { return promoActive; }
    public void setPromoActive(boolean promoActive) { this.promoActive = promoActive; }

    public boolean isPromoReviewNeeded() { return promoReviewNeeded; }
    public void setPromoReviewNeeded(boolean promoReviewNeeded) { this.promoReviewNeeded = promoReviewNeeded; }

    public boolean isPromotionValid() {
        return promotionValid || (promoActive && discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0
                && (promoStart == null || !Instant.now().isBefore(promoStart))
                && (promoEnd == null || !Instant.now().isAfter(promoEnd)));
    }
    public void setPromotionValid(boolean promotionValid) { this.promotionValid = promotionValid; }

    public BigDecimal getEffectivePrice() {
        if (effectivePrice != null) return effectivePrice;
        return isPromotionValid() && discountPrice != null ? discountPrice : getRetailPrice();
    }
    public void setEffectivePrice(BigDecimal effectivePrice) { this.effectivePrice = effectivePrice; }

    public boolean isHasSerialNumber() { return hasSerialNumber; }
    public void setHasSerialNumber(boolean hasSerialNumber) { this.hasSerialNumber = hasSerialNumber; }

    public int getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(int warrantyMonths) { this.warrantyMonths = warrantyMonths; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getStockAvailable() { return stockAvailable; }
    public void setStockAvailable(int stockAvailable) { this.stockAvailable = stockAvailable; }

    @Override
    public String toString() {
        return getDisplayName() + " (" + (sku != null ? sku : "") + ")";
    }
}
