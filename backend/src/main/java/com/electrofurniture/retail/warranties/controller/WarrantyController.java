package com.electrofurniture.retail.warranties.controller;

import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.warranties.dto.WarrantyDtos.*;
import com.electrofurniture.retail.warranties.service.WarrantyService;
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
@RequestMapping("/api/v1/warranties")
@RequiredArgsConstructor
@Tag(name = "Warranties & SAV", description = "Appliance warranty certificates, serial number checks and SAV repair claims")
public class WarrantyController {

    private final WarrantyService warrantyService;

    @GetMapping
    @Operation(summary = "Search warranties with pagination and filters")
    public ResponseEntity<Page<WarrantyResponse>> searchWarranties(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(warrantyService.searchWarranties(user.getStoreId(), customerId, status, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get warranty details by ID")
    public ResponseEntity<WarrantyResponse> getWarranty(
            @PathVariable UUID id) {

        return ResponseEntity.ok(warrantyService.getWarranty(id));
    }

    @GetMapping("/check")
    @Operation(summary = "Instant serial number warranty status check")
    public ResponseEntity<WarrantyCheckResponse> checkWarranty(
            @RequestParam String serialNumber) {

        return ResponseEntity.ok(warrantyService.checkWarrantyStatus(serialNumber));
    }

    @PostMapping
    @Operation(summary = "Create warranty certificate")
    public ResponseEntity<WarrantyResponse> createWarranty(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateWarrantyRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warrantyService.createWarranty(user.getStoreId(), request, user));
    }

    @PostMapping("/{id}/claims")
    @Operation(summary = "Create warranty SAV claim for device repair")
    public ResponseEntity<WarrantyClaimResponse> createClaim(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody CreateWarrantyClaimRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warrantyService.createClaim(id, request, user));
    }

    @GetMapping("/claims")
    @Operation(summary = "Search warranty claims with pagination")
    public ResponseEntity<Page<WarrantyClaimResponse>> searchClaims(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(warrantyService.searchClaims(user.getStoreId(), status, pageable));
    }

    @GetMapping("/claims/{claimId}")
    @Operation(summary = "Get warranty claim by ID")
    public ResponseEntity<WarrantyClaimResponse> getClaim(
            @PathVariable UUID claimId) {

        return ResponseEntity.ok(warrantyService.getClaim(claimId));
    }

    @PutMapping("/claims/{claimId}/status")
    @Operation(summary = "Update warranty claim repair status")
    public ResponseEntity<WarrantyClaimResponse> updateClaimStatus(
            @AuthenticationPrincipal User user,
            @PathVariable UUID claimId,
            @Valid @RequestBody UpdateWarrantyClaimStatusRequest request) {

        return ResponseEntity.ok(warrantyService.updateClaimStatus(claimId, request, user));
    }
}
