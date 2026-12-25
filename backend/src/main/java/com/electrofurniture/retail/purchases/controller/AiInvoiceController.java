package com.electrofurniture.retail.purchases.controller;

import com.electrofurniture.retail.purchases.dto.PurchaseDtos.*;
import com.electrofurniture.retail.purchases.service.AiInvoiceService;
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
@RequestMapping("/api/v1/purchases/ai/scans")
@RequiredArgsConstructor
@Tag(name = "AI Invoice OCR", description = "AI OCR scanning, extraction and draft purchase conversion")
public class AiInvoiceController {

    private final AiInvoiceService aiInvoiceService;

    @GetMapping
    @Operation(summary = "List all invoice scans")
    public ResponseEntity<Page<InvoiceScanResponse>> listScans(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(aiInvoiceService.listScans(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice scan by ID")
    public ResponseEntity<InvoiceScanResponse> getScan(
            @PathVariable UUID id) {
        return ResponseEntity.ok(aiInvoiceService.getScan(id));
    }

    @PostMapping
    @Operation(summary = "Ingest invoice document / image scan")
    public ResponseEntity<InvoiceScanResponse> ingestScan(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody InvoiceScanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(aiInvoiceService.ingestInvoiceScan(user.getStoreId(), request, user));
    }

    @PostMapping("/{id}/corrections")
    @Operation(summary = "Record user correction on extracted fields")
    public ResponseEntity<Void> recordCorrection(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody InvoiceScanCorrectionRequest request) {
        aiInvoiceService.recordCorrection(id, request, user);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/convert")
    @Operation(summary = "Convert reviewed invoice scan to draft purchase invoice")
    public ResponseEntity<PurchaseResponse> convertToDraftPurchase(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestParam UUID warehouseId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(aiInvoiceService.convertToDraftPurchase(user.getStoreId(), id, warehouseId, user));
    }
}
