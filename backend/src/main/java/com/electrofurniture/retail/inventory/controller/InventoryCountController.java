package com.electrofurniture.retail.inventory.controller;

import com.electrofurniture.retail.inventory.dto.InventoryCountDtos.*;
import com.electrofurniture.retail.inventory.service.InventoryCountService;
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
@RequestMapping("/api/v1/inventory-counts")
@RequiredArgsConstructor
@Tag(name = "Inventory Count", description = "Periodic stock counting / inventory sessions")
public class InventoryCountController {

    private final InventoryCountService service;

    @GetMapping
    @Operation(summary = "List inventory count sessions")
    public ResponseEntity<Page<InventoryCountResponse>> list(
            @AuthenticationPrincipal User user,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.listCounts(user.getEffectiveStoreId(), pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one inventory count with items")
    public ResponseEntity<InventoryCountResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getCount(id));
    }

    @PostMapping
    @Operation(summary = "Create new inventory count session (snapshots expected quantities)")
    public ResponseEntity<InventoryCountResponse> create(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateCountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createSession(user.getEffectiveStoreId(), request, user));
    }

    @PostMapping("/{id}/record")
    @Operation(summary = "Record counted quantities (may be called multiple times)")
    public ResponseEntity<InventoryCountResponse> record(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody RecordCountRequest request) {
        return ResponseEntity.ok(service.recordCount(id, request, user));
    }

    @PostMapping("/{id}/finalize")
    @Operation(summary = "Finalize count: creates ADJUSTMENT movements for all differences")
    public ResponseEntity<InventoryCountResponse> finalize(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(service.finalizeCount(id, user));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an in-progress count")
    public ResponseEntity<InventoryCountResponse> cancel(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(service.cancelCount(id, user));
    }
}