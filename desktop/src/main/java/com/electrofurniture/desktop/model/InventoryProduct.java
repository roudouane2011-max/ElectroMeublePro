package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Lightweight product model returned by ProductWizardDialog after creation.
 * Also used for stock display.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InventoryProduct {

    private String id;
    public String sku;
    private String barcode;
    public String name;
    private String nameAr;
    private String nameFr;
    private String category;
    private String categoryAr;
    private String brand;
    private String brandName;
    private String warehouse;
    private String unit;
    private int quantity;
    private int quantityPhysical;
    private int quantityAvailable;
    private int minStock;
    private int maxStock;
    private String level;
    private String levelClass;
    private String imagePath;
    private String description;
    private String descriptionAr;

    @JsonProperty("purchasePrice")
    private BigDecimal purchasePrice;

    @JsonProperty("retailPrice")
    private BigDecimal retailPrice;

    @JsonProperty("salePrice")
    private BigDecimal salePrice;

    @JsonProperty("wholesalePrice")
    private BigDecimal wholesalePrice;

    private boolean hasSerialNumber;
    private int warrantyMonths;

    public InventoryProduct() {}

    public InventoryProduct(String name, String sku, String category, String warehouse,
                            int quantity, int maxStock, String level, String levelClass,
                            String imagePath, String brand, String priceText) {
        this.name = name;
        this.nameAr = name;
        this.sku = sku;
        this.category = category;
        this.categoryAr = category;
        this.warehouse = warehouse;
        this.quantity = quantity;
        this.quantityAvailable = quantity;
        this.maxStock = maxStock;
        this.level = level;
        this.levelClass = levelClass;
        this.imagePath = imagePath;
        this.brand = brand;
        this.brandName = brand;
    }


    // ═══ Compatibility constructor — matches 12-arg call from ProductWizardDialog ═══
    public InventoryProduct(String name, String sku, String category, String warehouse,
                            Integer quantity, int maxStock, String level, String levelClass,
                            String imagePath, String brand, String priceText, String description) {
        this.name = name;
        this.nameAr = name;
        this.sku = sku;
        this.category = category;
        this.categoryAr = category;
        this.warehouse = warehouse;
        this.quantity = quantity != null ? quantity : 0;
        this.quantityAvailable = this.quantity;
        this.maxStock = maxStock;
        this.level = level;
        this.levelClass = levelClass;
        this.imagePath = imagePath;
        this.brand = brand;
        this.brandName = brand;
        this.description = description;
        this.descriptionAr = description;
    }

    // ═══ Getters & Setters ═══
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNameAr() { return nameAr; }
    public void setNameAr(String nameAr) { this.nameAr = nameAr; }

    public String getNameFr() { return nameFr; }
    public void setNameFr(String nameFr) { this.nameFr = nameFr; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCategoryAr() { return categoryAr; }
    public void setCategoryAr(String categoryAr) { this.categoryAr = categoryAr; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }

    public String getWarehouse() { return warehouse; }
    public void setWarehouse(String warehouse) { this.warehouse = warehouse; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getQuantityPhysical() { return quantityPhysical; }
    public void setQuantityPhysical(int quantityPhysical) { this.quantityPhysical = quantityPhysical; }

    public int getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(int quantityAvailable) { this.quantityAvailable = quantityAvailable; }

    public int getMinStock() { return minStock; }
    public void setMinStock(int minStock) { this.minStock = minStock; }

    public int getMaxStock() { return maxStock; }
    public void setMaxStock(int maxStock) { this.maxStock = maxStock; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getLevelClass() { return levelClass; }
    public void setLevelClass(String levelClass) { this.levelClass = levelClass; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDescriptionAr() { return descriptionAr; }
    public void setDescriptionAr(String descriptionAr) { this.descriptionAr = descriptionAr; }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }

    public BigDecimal getRetailPrice() { return retailPrice; }
    public void setRetailPrice(BigDecimal retailPrice) { this.retailPrice = retailPrice; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }

    public BigDecimal getWholesalePrice() { return wholesalePrice; }
    public void setWholesalePrice(BigDecimal wholesalePrice) { this.wholesalePrice = wholesalePrice; }

    public boolean isHasSerialNumber() { return hasSerialNumber; }
    public void setHasSerialNumber(boolean hasSerialNumber) { this.hasSerialNumber = hasSerialNumber; }

    public int getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(int warrantyMonths) { this.warrantyMonths = warrantyMonths; }
}