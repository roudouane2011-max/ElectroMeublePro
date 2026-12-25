package com.electrofurniture.retail.sync.controller;

import com.electrofurniture.retail.sync.dto.SyncDtos.*;
import com.electrofurniture.retail.sync.service.SyncService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sync")
@RequiredArgsConstructor
@Tag(name = "Offline Sync Engine", description = "POS offline catalog cache pull and offline sales push")
public class SyncController {

    private final SyncService syncService;

    @GetMapping("/status")
    @Operation(summary = "Check sync engine status and server time")
    public ResponseEntity<SyncStatusResponse> getStatus(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(syncService.getStatus(user.getStoreId()));
    }

    @GetMapping("/pull")
    @PreAuthorize("hasAuthority('SALE_CREATE') or hasAuthority('PRODUCT_VIEW') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Operation(summary = "Pull product catalog, stock levels, customers and settings for offline cache")
    public ResponseEntity<SyncPullResponse> pullCatalog(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(required = false) UUID warehouseId) {
        return ResponseEntity.ok(syncService.pullCatalog(user.getStoreId(), since, warehouseId));
    }

    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('SALE_CREATE') or hasAuthority('PRODUCT_VIEW') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Operation(summary = "Incremental sync endpoint returning delta changes (products, stock, customers, sales, installments, deletions) since a timestamp")
    public ResponseEntity<SyncChangesResponse> getChanges(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(required = false) UUID warehouseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(syncService.getChangesSince(user.getStoreId(), since, warehouseId, page, size));
    }

    @PostMapping("/push")
    @PreAuthorize("hasAuthority('SALE_CREATE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Operation(summary = "Push offline recorded sales and payments to server with idempotency")
    public ResponseEntity<SyncPushResponse> pushSales(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SyncPushRequest request) {
        return ResponseEntity.ok(syncService.pushOfflineSales(user.getStoreId(), request, user));
    }
}
