package com.electrofurniture.retail.products.controller;

import com.electrofurniture.retail.products.dto.ProductDtos.*;
import com.electrofurniture.retail.products.entity.Brand;
import com.electrofurniture.retail.products.entity.Category;
import com.electrofurniture.retail.products.service.ProductService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog management")
public class ProductController {

    private final ProductService productService;

    // ── Products ─────────────────────────────────────────────

    @GetMapping("/products")
    @Operation(summary = "Search products in the store")
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "nameAr", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(productService.searchProducts(user.getStoreId(), search, pageable));
    }

    @GetMapping("/products/{id}")
    @Operation(summary = "Get product by ID")
    public ResponseEntity<ProductResponse> getProduct(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProduct(user.getStoreId(), id));
    }

    @GetMapping("/products/barcode/{barcode}")
    @Operation(summary = "Get product by barcode (for POS scanner)")
    public ResponseEntity<ProductResponse> getByBarcode(
            @AuthenticationPrincipal User user,
            @PathVariable String barcode) {
        return ResponseEntity.ok(productService.getByBarcode(user.getStoreId(), barcode));
    }

    @PostMapping("/products")
    @Operation(summary = "Create a new product")
    public ResponseEntity<ProductResponse> createProduct(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateProductRequest request) {
        ProductResponse product = productService.createProduct(user.getStoreId(), request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }

    @PutMapping("/products/{id}")
    @Operation(summary = "Update a product")
    public ResponseEntity<ProductResponse> updateProduct(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(user.getStoreId(), id, request, user));
    }

    @PutMapping("/products/{id}/promotion")
    @Operation(summary = "Update product promotion (discount, dates, status)")
    public ResponseEntity<ProductResponse> updatePromotion(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody PromoUpdateRequest request) {
        return ResponseEntity.ok(productService.updatePromotion(user.getStoreId(), id, request, user));
    }

    @DeleteMapping("/products/{id}")
    @Operation(summary = "Soft delete a product")
    public ResponseEntity<Void> deleteProduct(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        productService.deleteProduct(user.getStoreId(), id, user);
        return ResponseEntity.noContent().build();
    }

    // ── Categories ────────────────────────────────────────────

    @GetMapping("/categories")
    @Operation(summary = "List all categories")
    public ResponseEntity<List<Category>> getCategories(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(productService.getCategories(user.getStoreId()));
    }

    @PostMapping("/categories")
    @Operation(summary = "Create a category")
    public ResponseEntity<Category> createCategory(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(productService.createCategory(user.getStoreId(), request));
    }

    // ── Brands ────────────────────────────────────────────────

    @GetMapping("/brands")
    @Operation(summary = "List all brands")
    public ResponseEntity<List<Brand>> getBrands(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(productService.getBrands(user.getStoreId()));
    }

    @PostMapping("/brands")
    @Operation(summary = "Create a brand")
    public ResponseEntity<Brand> createBrand(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody BrandRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(productService.createBrand(user.getStoreId(), request));
    }
}
