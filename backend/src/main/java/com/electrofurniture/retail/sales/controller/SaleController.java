package com.electrofurniture.retail.sales.controller;

import com.electrofurniture.retail.sales.dto.SaleDtos.*;
import com.electrofurniture.retail.sales.service.SaleService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sales")
@RequiredArgsConstructor
@Tag(name = "Sales & POS", description = "Point of sale, invoicing, and order management")
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    @Operation(summary = "Create and confirm a POS sale")
    public ResponseEntity<SaleResponse> createSale(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateSaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(saleService.createSale(user.getStoreId(), request, user));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get sale details by ID")
    public ResponseEntity<SaleResponse> getSale(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(saleService.getSale(user.getStoreId(), id));
    }

    @GetMapping
    @Operation(summary = "Search sales with pagination")
    public ResponseEntity<Page<SaleResponse>> searchSales(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "saleDate") Pageable pageable) {
        return ResponseEntity.ok(saleService.searchSales(user.getStoreId(), customerId, status, search, pageable));
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Void sale and reverse inventory movements")
    public ResponseEntity<SaleResponse> voidSale(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestParam UUID warehouseId,
            @Valid @RequestBody VoidSaleRequest request) {
        return ResponseEntity.ok(saleService.voidSale(user.getStoreId(), id, warehouseId, request, user));
    }
}
