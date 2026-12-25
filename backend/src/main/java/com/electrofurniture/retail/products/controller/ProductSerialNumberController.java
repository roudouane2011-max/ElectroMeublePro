package com.electrofurniture.retail.products.controller;

import com.electrofurniture.retail.products.dto.SerialDtos.*;
import com.electrofurniture.retail.products.service.ProductSerialNumberService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Product Serial Numbers", description = "Appliance S/N tracking and warranty verification")
public class ProductSerialNumberController {

    private final ProductSerialNumberService serialService;

    @PostMapping("/products/{id}/serials")
    @Operation(summary = "Register serial numbers for a product (e.g. appliances received)")
    public ResponseEntity<List<SerialResponse>> registerSerials(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody RegisterSerialsRequest request) {
        List<SerialResponse> responses = serialService.registerSerials(user.getStoreId(), id, request.getSerialNumbers(), user);
        return ResponseEntity.status(HttpStatus.CREATED).body(responses);
    }

    @GetMapping("/products/{id}/serials")
    @Operation(summary = "List registered serial numbers for a product")
    public ResponseEntity<List<SerialResponse>> getProductSerials(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(serialService.getProductSerials(user.getStoreId(), id, status));
    }

    @GetMapping("/serials/{serialNumber}")
    @Operation(summary = "Lookup product and warranty info by serial number (for barcode scanner / POS)")
    public ResponseEntity<SerialLookupResponse> lookupSerial(
            @AuthenticationPrincipal User user,
            @PathVariable String serialNumber) {
        return ResponseEntity.ok(serialService.lookupSerial(user.getStoreId(), serialNumber));
    }
}
