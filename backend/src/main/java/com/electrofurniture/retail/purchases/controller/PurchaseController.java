package com.electrofurniture.retail.purchases.controller;

import com.electrofurniture.retail.purchases.dto.PurchaseDtos.*;
import com.electrofurniture.retail.purchases.service.PurchaseService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/purchases")
@RequiredArgsConstructor
@Tag(name = "Purchases", description = "Purchases, procurement, inventory cost snapshots and supplier invoices")
public class PurchaseController {

    private final PurchaseService purchaseService;

    @GetMapping
    @Operation(summary = "Search purchases with pagination and filters")
    public ResponseEntity<Page<PurchaseResponse>> searchPurchases(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(purchaseService.searchPurchases(
                user.getStoreId(), supplierId, status, startDate, endDate, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get purchase by ID")
    public ResponseEntity<PurchaseResponse> getPurchase(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {

        return ResponseEntity.ok(purchaseService.getPurchase(user.getStoreId(), id));
    }

    @PostMapping
    @Operation(summary = "Create a draft purchase invoice (or confirm immediately)")
    public ResponseEntity<PurchaseResponse> createPurchase(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreatePurchaseRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(purchaseService.createPurchase(user.getStoreId(), request, user));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm draft purchase invoice, update stock and register serial numbers")
    public ResponseEntity<PurchaseResponse> confirmPurchase(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody(required = false) ConfirmPurchaseRequest request) {

        return ResponseEntity.ok(purchaseService.confirmPurchase(user.getStoreId(), id, request, user));
    }

    @PostMapping("/{id}/payments")
    @Operation(summary = "Record payment towards a purchase invoice")
    public ResponseEntity<PurchaseResponse> addPayment(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody PurchasePaymentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(purchaseService.addPayment(user.getStoreId(), id, request, user));
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Void purchase invoice and reverse stock movements")
    public ResponseEntity<PurchaseResponse> voidPurchase(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody VoidPurchaseRequest request) {

        return ResponseEntity.ok(purchaseService.voidPurchase(user.getStoreId(), id, request, user));
    }
}
