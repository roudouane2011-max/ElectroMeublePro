package com.electrofurniture.retail.inventory.controller;

import com.electrofurniture.retail.inventory.entity.StockBalance;
import com.electrofurniture.retail.inventory.entity.Warehouse;
import com.electrofurniture.retail.inventory.service.InventoryService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Stock management and warehouse operations")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/stock/{productId}")
    @Operation(summary = "Get stock levels for a product across all warehouses")
    public ResponseEntity<List<StockBalance>> getProductStock(
            @PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.getProductStock(productId));
    }

    @GetMapping("/stock/{productId}/available")
    @Operation(summary = "Get total available quantity for a product")
    public ResponseEntity<Integer> getAvailable(@PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.getTotalAvailable(productId));
    }

    @GetMapping("/stock/low")
    @Operation(summary = "Get products with low stock")
    public ResponseEntity<List<StockBalance>> getLowStock(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "5") int threshold) {
        return ResponseEntity.ok(inventoryService.getLowStockProducts(user.getStoreId(), threshold));
    }

    @PostMapping("/stock/adjust")
    @Operation(summary = "Manual stock adjustment")
    public ResponseEntity<Void> adjustStock(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody StockAdjustRequest request) {
        inventoryService.recordMovement(
            user.getStoreId(), request.getProductId(), request.getWarehouseId(),
            "ADJUSTMENT", request.getQuantityChange(), request.getUnitCost(),
            "MANUAL", null, request.getNotes(), user
        );
        return ResponseEntity.ok().build();
    }

    @GetMapping("/warehouses")
    @Operation(summary = "List all active warehouses for the store")
    public ResponseEntity<List<Warehouse>> getWarehouses(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(inventoryService.getWarehouses(user.getStoreId()));
    }

    @PostMapping("/warehouses")
    @Operation(summary = "Create a warehouse")
    public ResponseEntity<Warehouse> createWarehouse(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateWarehouseRequest request) {
        Warehouse w = new Warehouse();
        w.setName(request.getName());
        w.setLocationType(request.getLocationType() != null ? request.getLocationType() : "MAIN_STORE");
        w.setAddress(request.getAddress());
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
                .body(inventoryService.createWarehouse(user.getStoreId(), w));
    }

    @PostMapping("/stock/transfer")
    @Operation(summary = "Transfer stock between warehouses")
    public ResponseEntity<Void> transferStock(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody StockTransferRequest request) {
        inventoryService.transferStock(
            user.getStoreId(), request.getProductId(),
            request.getFromWarehouseId(), request.getToWarehouseId(),
            request.getQuantity(), request.getNotes(), user
        );
        return ResponseEntity.ok().build();
    }

    @GetMapping("/stock/movements")
    @Operation(summary = "Get stock movements history")
    public ResponseEntity<org.springframework.data.domain.Page<com.electrofurniture.retail.inventory.entity.StockMovement>> getMovements(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID productId,
            @org.springframework.data.web.PageableDefault(size = 30, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC)
            org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getMovements(user.getStoreId(), productId, pageable));
    }

    // ── DTOs ────────────────────────────────────────────────
    @Data
    public static class StockAdjustRequest {
        @NotNull private UUID productId;
        @NotNull private UUID warehouseId;
        @NotNull private Integer quantityChange;
        private BigDecimal unitCost;
        @NotBlank private String notes;
    }

    @Data
    public static class StockTransferRequest {
        @NotNull private UUID productId;
        @NotNull private UUID fromWarehouseId;
        @NotNull private UUID toWarehouseId;
        @NotNull private Integer quantity;
        private String notes;
    }

    @Data
    public static class CreateWarehouseRequest {
        @NotBlank private String name;
        private String locationType;
        private String address;
    }
}
