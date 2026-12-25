package com.electrofurniture.retail.suppliers.controller;

import com.electrofurniture.retail.suppliers.dto.SupplierDtos.*;
import com.electrofurniture.retail.suppliers.service.SupplierService;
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
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Tag(name = "Suppliers", description = "Supplier management and accounts payable ledger")
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    @Operation(summary = "Search suppliers with pagination")
    public ResponseEntity<Page<SupplierResponse>> searchSuppliers(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(supplierService.searchSuppliers(user.getStoreId(), search, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get supplier by ID")
    public ResponseEntity<SupplierResponse> getSupplier(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(supplierService.getSupplier(user.getStoreId(), id));
    }

    @PostMapping
    @Operation(summary = "Create a new supplier")
    public ResponseEntity<SupplierResponse> createSupplier(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateSupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplierService.createSupplier(user.getStoreId(), request, user));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update supplier details")
    public ResponseEntity<SupplierResponse> updateSupplier(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSupplierRequest request) {
        return ResponseEntity.ok(supplierService.updateSupplier(user.getStoreId(), id, request, user));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete supplier (soft-delete)")
    public ResponseEntity<Void> deleteSupplier(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        supplierService.deleteSupplier(user.getStoreId(), id, user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/transactions")
    @Operation(summary = "Get supplier transaction ledger")
    public ResponseEntity<Page<SupplierTransactionResponse>> getSupplierTransactions(
            @PathVariable UUID id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(supplierService.getSupplierTransactions(id, pageable));
    }
}
