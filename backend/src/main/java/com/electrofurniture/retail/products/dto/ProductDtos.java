package com.electrofurniture.retail.products.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class ProductDtos {

    @Data
    public static class CreateProductRequest {
        @NotBlank(message = "Arabic name is required")
        private String nameAr;

        private String nameFr;
        private String nameEn;

        @NotBlank(message = "SKU is required")
        private String sku;

        private String barcode;
        private UUID categoryId;
        private UUID brandId;

        @NotBlank
        private String productType = "OTHER";

        private String model;
        private String descriptionAr;
        private String descriptionFr;

        @NotNull(message = "Purchase price is required")
        @DecimalMin(value = "0.0", message = "Purchase price must be non-negative")
        private BigDecimal purchasePrice;

        @NotNull(message = "Retail price is required")
        @DecimalMin(value = "0.0", message = "Retail price must be non-negative")
        private BigDecimal retailPrice;

        private BigDecimal wholesalePrice;
        private BigDecimal discountPrice;
        private Instant promoStart;
        private Instant promoEnd;
        private Boolean promoActive;
        private Boolean promoReviewNeeded;

        @DecimalMin("0") @DecimalMax("100")
        private BigDecimal taxRate = BigDecimal.ZERO;

        private String unit = "UNIT";
        private BigDecimal weightKg;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;
        private String color;
        private String material;
        private Integer numPieces;
        private String designGroup;
        private boolean customOrder = false;
        private BigDecimal assemblyCost;
        private BigDecimal deliveryCost;
        private boolean hasSerialNumber = false;

        @Min(0)
        private int warrantyMonths = 0;
    }

    @Data
    public static class PromoUpdateRequest {
        private BigDecimal discountPrice;
        private Instant promoStart;
        private Instant promoEnd;
        private Boolean promoActive;
        private Boolean promoReviewNeeded;
    }

    @Data
    public static class ProductResponse {
        private UUID id;
        private String sku;
        private String barcode;
        private String nameAr;
        private String nameFr;
        private String nameEn;
        private String productType;
        private String model;
        private CategoryInfo category;
        private BrandInfo brand;
        private BigDecimal purchasePrice;
        private BigDecimal retailPrice;
        private BigDecimal wholesalePrice;
        private BigDecimal discountPrice;
        private Instant promoStart;
        private Instant promoEnd;
        private boolean promoActive;
        private UUID promoCreatedBy;
        private boolean promoReviewNeeded;
        private boolean promotionValid;
        private BigDecimal effectivePrice;
        private BigDecimal taxRate;
        private String unit;
        private BigDecimal weightKg;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;
        private String color;
        private String material;
        private Integer numPieces;
        private boolean hasSerialNumber;
        private int warrantyMonths;
        private boolean active;
        private String primaryImageUrl;
        // Stock info (populated by inventory service)
        private Integer stockAvailable;
        private Integer stockPhysical;
    }

    @Data
    public static class CategoryInfo {
        private UUID id;
        private String nameAr;
        private String nameFr;
    }

    @Data
    public static class BrandInfo {
        private UUID id;
        private String name;
    }

    @Data
    public static class CategoryRequest {
        @NotBlank
        private String nameAr;
        private String nameFr;
        private String nameEn;
        private UUID parentId;
        private String icon;
        private int sortOrder = 0;
    }

    @Data
    public static class BrandRequest {
        @NotBlank
        private String name;
        private String country;
        private String logoUrl;
    }
}
