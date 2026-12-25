package com.electrofurniture.retail.customers.controller;

import com.electrofurniture.retail.customers.dto.CustomerDocumentDtos.*;
import com.electrofurniture.retail.customers.service.CustomerDocumentService;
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
@RequestMapping("/api/v1/customers/{customerId}")
@RequiredArgsConstructor
@Tag(name = "Customer Documents", description = "Customer documents and credit checklist validation")
public class CustomerDocumentController {

    private final CustomerDocumentService documentService;

    @GetMapping("/documents")
    @Operation(summary = "Get all documents for a customer")
    public ResponseEntity<List<CustomerDocumentResponse>> getDocuments(
            @PathVariable UUID customerId) {
        return ResponseEntity.ok(documentService.getDocumentsByCustomer(customerId));
    }

    @PostMapping("/documents")
    @Operation(summary = "Upload or register a customer document")
    public ResponseEntity<CustomerDocumentResponse> uploadDocument(
            @AuthenticationPrincipal User user,
            @PathVariable UUID customerId,
            @Valid @RequestBody UploadDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadDocument(customerId, request, user));
    }

    @GetMapping("/credit-checklist")
    @Operation(summary = "Get customer credit file checklist and completion score")
    public ResponseEntity<CreditChecklistStatus> getChecklistStatus(
            @PathVariable UUID customerId) {
        return ResponseEntity.ok(documentService.getChecklistStatus(customerId));
    }
}
