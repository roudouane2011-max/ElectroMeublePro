package com.electrofurniture.retail.products.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ConflictException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.products.dto.ProductDtos.*;
import com.electrofurniture.retail.products.entity.*;
import com.electrofurniture.retail.products.repository.*;
import com.electrofurniture.retail.inventory.repository.StockBalanceRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final StoreRepository storeRepository;
    private final ProductImageResolverService imageResolverService;
    private final AuditService auditService;
    private final StockBalanceRepository stockBalanceRepository;

    // ── Products ───────────────────────────────────────────────

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(UUID storeId, String search, Pageable pageable) {
        Page<Product> page;
        if (search == null || search.trim().isEmpty()) {
            page = productRepository.findByStoreIdAndDeletedAtIsNull(storeId, pageable);
        } else {
            page = productRepository.searchByStore(storeId, "%" + search.trim().toLowerCase() + "%", pageable);
        }

        List<UUID> productIds = page.getContent().stream().map(Product::getId).toList();
        Map<UUID, Integer> stockMap = new HashMap<>();
        if (!productIds.isEmpty()) {
            try {
                List<Object[]> rows = stockBalanceRepository.getTotalAvailableForProducts(productIds);
                for (Object[] row : rows) {
                    if (row != null && row.length >= 2 && row[0] != null && row[1] != null) {
                        stockMap.put((UUID) row[0], ((Number) row[1]).intValue());
                    }
                }
            } catch (Exception ex) {
                log.warn("Could not batch load stock for products: {}", ex.getMessage());
            }
        }

        return page.map(p -> toResponse(p, stockMap.getOrDefault(p.getId(), 0)));
    }

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID storeId, UUID productId) {
        Product product = productRepository.findById(productId)
            .filter(p -> p.getStore().getId().equals(storeId) && p.getDeletedAt() == null)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        int available = 0;
        try {
            available = stockBalanceRepository.getTotalAvailable(productId);
        } catch (Exception ignored) {}
        return toResponse(product, available);
    }

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @Transactional(readOnly = true)
    public ProductResponse getByBarcode(UUID storeId, String barcode) {
        Product product = productRepository.findByBarcodeAndStoreIdAndDeletedAtIsNull(barcode, storeId)
            .orElseThrow(() -> new ResourceNotFoundException("Product with barcode", barcode));
        int available = 0;
        try {
            available = stockBalanceRepository.getTotalAvailable(product.getId());
        } catch (Exception ignored) {}
        return toResponse(product, available);
    }

    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @Transactional
    public ProductResponse createProduct(UUID storeId, CreateProductRequest request, User currentUser) {
        // Check SKU uniqueness
        if (productRepository.existsBySkuAndStoreIdAndDeletedAtIsNull(request.getSku(), storeId)) {
            throw new ConflictException("Product with SKU '" + request.getSku() + "' already exists");
        }

        // Check Barcode uniqueness (Section 10)
        if (request.getBarcode() != null && !request.getBarcode().isBlank()) {
            productRepository.findByBarcodeAndStoreIdAndDeletedAtIsNull(request.getBarcode().trim(), storeId)
                .ifPresent(existing -> {
                    throw new ConflictException("الباركود '" + request.getBarcode() + "' مستخدم بالفعل لمنتج آخر: " + existing.getNameAr());
                });
        }

        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Product product = new Product();
        product.setStore(store);
        mapRequestToProduct(request, product, storeId, currentUser);
        product.setCreatedByUser(currentUser);

        product = productRepository.save(product);
        log.info("Product created: {} [{}] by user {}", product.getSku(), product.getId(), currentUser.getId());

        if (product.getDiscountPrice() != null) {
            auditService.log(storeId, currentUser, "PROMOTION_CREATED", "PRODUCT", product.getId(),
                    null, "Promo: " + product.getDiscountPrice() + " DZD (Active: " + product.isPromoActive() + ")");
        }

        return toResponse(product);
    }

    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    @Transactional
    public ProductResponse updateProduct(UUID storeId, UUID productId, CreateProductRequest request, User currentUser) {
        Product product = productRepository.findById(productId)
            .filter(p -> p.getStore().getId().equals(storeId) && p.getDeletedAt() == null)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        // Check SKU uniqueness if changed
        if (!product.getSku().equals(request.getSku()) &&
            productRepository.existsBySkuAndStoreIdAndDeletedAtIsNull(request.getSku(), storeId)) {
            throw new ConflictException("Product with SKU '" + request.getSku() + "' already exists");
        }

        BigDecimal oldDiscount = product.getDiscountPrice();
        boolean wasActive = product.isPromoActive();
        Instant oldStart = product.getPromoStart();
        Instant oldEnd = product.getPromoEnd();

        mapRequestToProduct(request, product, storeId, currentUser);
        product.setUpdatedByUser(currentUser);
        product = productRepository.save(product);

        // Audit log on promotion create / change / end
        if (wasActive && (!product.isPromoActive() || product.getDiscountPrice() == null)) {
            auditService.log(storeId, currentUser, "PROMOTION_ENDED", "PRODUCT", product.getId(),
                    "Old Promo: " + oldDiscount + " DZD", "ENDED");
        } else if (!wasActive && product.isPromoActive() && product.getDiscountPrice() != null) {
            auditService.log(storeId, currentUser, "PROMOTION_CREATED", "PRODUCT", product.getId(),
                    null, "Promo: " + product.getDiscountPrice() + " DZD");
        } else if (product.isPromoActive() && oldDiscount != null && product.getDiscountPrice() != null &&
                   (!oldDiscount.equals(product.getDiscountPrice()) ||
                    (oldStart == null ? product.getPromoStart() != null : !oldStart.equals(product.getPromoStart())) ||
                    (oldEnd == null ? product.getPromoEnd() != null : !oldEnd.equals(product.getPromoEnd())))) {
            auditService.log(storeId, currentUser, "PROMOTION_UPDATED", "PRODUCT", product.getId(),
                    "Old: " + oldDiscount + " DZD", "New: " + product.getDiscountPrice() + " DZD");
        }

        return toResponse(product);
    }

    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    @Transactional
    public ProductResponse updatePromotion(UUID storeId, UUID productId, PromoUpdateRequest req, User currentUser) {
        Product product = productRepository.findById(productId)
            .filter(p -> p.getStore().getId().equals(storeId) && p.getDeletedAt() == null)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        BigDecimal oldDiscount = product.getDiscountPrice();
        boolean wasActive = product.isPromoActive();

        CreateProductRequest dummy = new CreateProductRequest();
        dummy.setDiscountPrice(req.getDiscountPrice());
        dummy.setPromoStart(req.getPromoStart());
        dummy.setPromoEnd(req.getPromoEnd());
        dummy.setPromoActive(req.getPromoActive());
        dummy.setPromoReviewNeeded(req.getPromoReviewNeeded());
        dummy.setRetailPrice(product.getRetailPrice());
        dummy.setPurchasePrice(product.getPurchasePrice());

        validatePromotion(dummy, product, currentUser);
        product.setUpdatedByUser(currentUser);
        product = productRepository.save(product);

        if (wasActive && (!product.isPromoActive() || product.getDiscountPrice() == null)) {
            auditService.log(storeId, currentUser, "PROMOTION_ENDED", "PRODUCT", product.getId(),
                    "Old Promo: " + oldDiscount + " DZD", "ENDED");
        } else if (!wasActive && product.isPromoActive() && product.getDiscountPrice() != null) {
            auditService.log(storeId, currentUser, "PROMOTION_CREATED", "PRODUCT", product.getId(),
                    null, "Promo: " + product.getDiscountPrice() + " DZD");
        } else if (product.isPromoActive() && product.getDiscountPrice() != null) {
            auditService.log(storeId, currentUser, "PROMOTION_UPDATED", "PRODUCT", product.getId(),
                    "Old: " + oldDiscount + " DZD", "New: " + product.getDiscountPrice() + " DZD");
        }

        int available = 0;
        try {
            available = stockBalanceRepository.getTotalAvailable(product.getId());
        } catch (Exception ignored) {}
        return toResponse(product, available);
    }

    @PreAuthorize("hasAuthority('PRODUCT_DELETE')")
    @Transactional
    public void deleteProduct(UUID storeId, UUID productId, User currentUser) {
        Product product = productRepository.findById(productId)
            .filter(p -> p.getStore().getId().equals(storeId) && p.getDeletedAt() == null)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        product.setDeletedAt(Instant.now());
        product.setDeletedBy(currentUser.getId());
        productRepository.save(product);
        log.info("Product soft-deleted: {} by user {}", productId, currentUser.getId());
    }

    // ── Categories ─────────────────────────────────────────────

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @Transactional(readOnly = true)
    public List<Category> getCategories(UUID storeId) {
        return categoryRepository.findByStoreIdAndDeletedAtIsNullOrderBySortOrder(storeId);
    }

    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @Transactional
    public Category createCategory(UUID storeId, CategoryRequest request) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Category category = new Category();
        category.setStore(store);
        category.setNameAr(request.getNameAr());
        category.setNameFr(request.getNameFr());
        category.setNameEn(request.getNameEn());
        category.setSortOrder(request.getSortOrder());
        category.setIcon(request.getIcon());

        if (request.getParentId() != null) {
            Category parent = categoryRepository.findById(request.getParentId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getParentId()));
            category.setParent(parent);
        }

        return categoryRepository.save(category);
    }

    // ── Brands ─────────────────────────────────────────────────

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @Transactional(readOnly = true)
    public List<Brand> getBrands(UUID storeId) {
        return brandRepository.findByStoreIdAndActiveTrue(storeId);
    }

    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @Transactional
    public Brand createBrand(UUID storeId, BrandRequest request) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Brand brand = new Brand();
        brand.setStore(store);
        brand.setName(request.getName());
        brand.setCountry(request.getCountry());
        brand.setLogoUrl(request.getLogoUrl());
        return brandRepository.save(brand);
    }

    // ── Mapping ────────────────────────────────────────────────

    private void mapRequestToProduct(CreateProductRequest req, Product product, UUID storeId, User currentUser) {
        product.setSku(req.getSku());
        product.setBarcode(req.getBarcode());
        product.setNameAr(req.getNameAr());
        product.setNameFr(req.getNameFr());
        product.setNameEn(req.getNameEn());
        product.setModel(req.getModel());
        product.setProductType(req.getProductType());
        product.setDescriptionAr(req.getDescriptionAr());
        product.setDescriptionFr(req.getDescriptionFr());
        product.setPurchasePrice(req.getPurchasePrice());
        product.setRetailPrice(req.getRetailPrice());
        product.setWholesalePrice(req.getWholesalePrice());
        product.setTaxRate(req.getTaxRate() != null ? req.getTaxRate() : java.math.BigDecimal.ZERO);
        product.setUnit(req.getUnit() != null ? req.getUnit() : "UNIT");
        product.setWeightKg(req.getWeightKg());
        product.setLengthCm(req.getLengthCm());
        product.setWidthCm(req.getWidthCm());
        product.setHeightCm(req.getHeightCm());
        product.setColor(req.getColor());
        product.setMaterial(req.getMaterial());
        product.setNumPieces(req.getNumPieces());
        product.setDesignGroup(req.getDesignGroup());
        product.setCustomOrder(req.isCustomOrder());
        product.setAssemblyCost(req.getAssemblyCost());
        product.setDeliveryCost(req.getDeliveryCost());
        product.setHasSerialNumber(req.isHasSerialNumber());
        product.setWarrantyMonths(req.getWarrantyMonths());

        validatePromotion(req, product, currentUser);

        if (req.getCategoryId() != null) {
            categoryRepository.findById(req.getCategoryId()).ifPresent(cat -> {
                validateCategoryAndTypeCompatibility(cat, req.getProductType());
                product.setCategory(cat);
            });
        }
        if (req.getBrandId() != null) {
            brandRepository.findById(req.getBrandId()).ifPresent(product::setBrand);
        }
    }

    private void validatePromotion(CreateProductRequest req, Product product, User currentUser) {
        BigDecimal promo = req.getDiscountPrice();
        if (promo != null && promo.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal retail = req.getRetailPrice() != null ? req.getRetailPrice() : product.getRetailPrice();
            if (retail != null && promo.compareTo(retail) >= 0) {
                throw new BusinessException("PROMO_EXCEEDS_RETAIL", "سعر العرض الترويجي يجب أن يكون أقل من سعر البيع بالتجزئة");
            }
            BigDecimal purchase = req.getPurchasePrice() != null ? req.getPurchasePrice() : product.getPurchasePrice();
            if (purchase != null && promo.compareTo(purchase) < 0) {
                var ctx = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                boolean hasPermission = ctx != null && ctx.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("SALE_BELOW_COST") || a.getAuthority().equals("ROLE_OWNER"));
                if (!hasPermission) {
                    throw new BusinessException("PROMO_BELOW_COST", "لا يمكن تحديد سعر ترويجي أقل من سعر التكلفة بدون صلاحية SALE_BELOW_COST");
                }
            }
            if (req.getPromoStart() != null && req.getPromoEnd() != null && req.getPromoEnd().isBefore(req.getPromoStart())) {
                throw new BusinessException("INVALID_PROMO_DATES", "تاريخ نهاية العرض يجب أن يكون بعد تاريخ البداية");
            }
            product.setDiscountPrice(promo);
            product.setPromoStart(req.getPromoStart());
            product.setPromoEnd(req.getPromoEnd());
            product.setPromoActive(req.getPromoActive() != null ? req.getPromoActive() : true);
            if (product.getPromoCreatedByUser() == null && currentUser != null) {
                product.setPromoCreatedByUser(currentUser);
            }
            product.setPromoReviewNeeded(Boolean.TRUE.equals(req.getPromoReviewNeeded()));
        } else {
            product.setDiscountPrice(null);
            product.setPromoStart(null);
            product.setPromoEnd(null);
            product.setPromoActive(false);
            product.setPromoReviewNeeded(false);
        }
    }

    private void validateCategoryAndTypeCompatibility(Category cat, String type) {
        if (cat == null || type == null || type.isBlank()) return;
        String catName = ((cat.getNameAr() != null ? cat.getNameAr() : "") + " " + (cat.getNameFr() != null ? cat.getNameFr() : "")).toLowerCase();
        String pType = type.toLowerCase();

        boolean isFurnitureCat = catName.contains("أثاث") || catName.contains("meuble") || catName.contains("furniture");
        boolean isApplianceCat = catName.contains("كهرب") || catName.contains("كهرومنزل") || catName.contains("electromenager") || catName.contains("appliance");

        boolean isApplianceType = pType.contains("refrigerator") || pType.contains("fridge") || pType.contains("washer") ||
                pType.contains("washing") || pType.contains("air_conditioner") || pType.contains("oven") || pType.contains("ثلاج") ||
                pType.contains("غسال") || pType.contains("مكيف") || pType.contains("شاش") || pType.contains("tv");

        boolean isFurnitureType = pType.contains("sofa") || pType.contains("bed") || pType.contains("wardrobe") ||
                pType.contains("table") || pType.contains("chair") || pType.contains("كنب") || pType.contains("نوم") ||
                pType.contains("خزان") || pType.contains("طاول");

        if (isFurnitureCat && isApplianceType) {
            throw new IllegalArgumentException("الفئة المختارة لا تسمح بهذا النوع من المنتجات (نوع أجهزة كهرومنزلية غير مسموح تحت فئة الأثاث).");
        }
        if (isApplianceCat && isFurnitureType) {
            throw new IllegalArgumentException("الفئة المختارة لا تسمح بهذا النوع من المنتجات (نوع أثاث غير مسموح تحت فئة الأجهزة المنزلية).");
        }
    }

    private ProductResponse toResponse(Product p) {
        ProductResponse r = new ProductResponse();
        r.setId(p.getId());
        r.setSku(p.getSku());
        r.setBarcode(p.getBarcode());
        r.setNameAr(p.getNameAr());
        r.setNameFr(p.getNameFr());
        r.setNameEn(p.getNameEn());
        r.setProductType(p.getProductType());
        r.setModel(p.getModel());
        r.setPurchasePrice(canViewCost() ? p.getPurchasePrice() : null);
        r.setRetailPrice(p.getRetailPrice());
        r.setWholesalePrice(p.getWholesalePrice());
        r.setDiscountPrice(p.getDiscountPrice());
        r.setPromoStart(p.getPromoStart());
        r.setPromoEnd(p.getPromoEnd());
        r.setPromoActive(p.isPromoActive());
        r.setPromoCreatedBy(p.getPromoCreatedByUser() != null ? p.getPromoCreatedByUser().getId() : null);
        r.setPromoReviewNeeded(p.isPromoReviewNeeded());
        r.setPromotionValid(p.isPromotionValid());
        r.setEffectivePrice(p.getEffectivePrice());
        r.setTaxRate(p.getTaxRate());
        r.setUnit(p.getUnit());
        r.setWeightKg(p.getWeightKg());
        r.setLengthCm(p.getLengthCm());
        r.setWidthCm(p.getWidthCm());
        r.setHeightCm(p.getHeightCm());
        r.setColor(p.getColor());
        r.setMaterial(p.getMaterial());
        r.setNumPieces(p.getNumPieces());
        r.setHasSerialNumber(p.isHasSerialNumber());
        r.setWarrantyMonths(p.getWarrantyMonths());
        r.setActive(p.isActive());

        if (p.getCategory() != null) {
            CategoryInfo ci = new CategoryInfo();
            ci.setId(p.getCategory().getId());
            ci.setNameAr(p.getCategory().getNameAr());
            ci.setNameFr(p.getCategory().getNameFr());
            r.setCategory(ci);
        }
        if (p.getBrand() != null) {
            BrandInfo bi = new BrandInfo();
            bi.setId(p.getBrand().getId());
            bi.setName(p.getBrand().getName());
            r.setBrand(bi);
        }

        // Resolved primary image cascading through 5 tiers
        r.setPrimaryImageUrl(imageResolverService.resolveImageUrl(p));

        return r;
    }

    private ProductResponse toResponse(Product p, Integer stockAvailable) {
        ProductResponse r = toResponse(p);
        r.setStockAvailable(stockAvailable != null ? stockAvailable : 0);
        return r;
    }

    private boolean canViewCost() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        for (var a : auth.getAuthorities()) {
            String name = a.getAuthority();
            if ("PRODUCT_COST".equals(name) || "ROLE_OWNER".equals(name) || "ROLE_ADMIN".equals(name) || "ROLE_MANAGER".equals(name)) {
                return true;
            }
        }
        return false;
    }
}
