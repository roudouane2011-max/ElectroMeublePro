package com.electrofurniture.retail.installments.controller;

import com.electrofurniture.retail.installments.dto.InstallmentDtos.*;
import com.electrofurniture.retail.installments.service.InstallmentService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/installments")
@RequiredArgsConstructor
@Tag(name = "Installments", description = "Installment plans and payment collection")
public class InstallmentController {

    private final InstallmentService installmentService;

    @GetMapping("/plans/{id}")
    @Operation(summary = "Get installment plan by ID")
    public ResponseEntity<InstallmentPlanResponse> getPlan(@PathVariable UUID id) {
        return ResponseEntity.ok(installmentService.getPlan(id));
    }

    @GetMapping("/sales/{saleId}")
    @Operation(summary = "Get installment plan by sale ID")
    public ResponseEntity<InstallmentPlanResponse> getPlanBySaleId(@PathVariable UUID saleId) {
        return installmentService.getPlanBySaleId(saleId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/overdue")
    @Operation(summary = "Get overdue installments list")
    public ResponseEntity<Page<InstallmentResponse>> getOverdueInstallments(
            @AuthenticationPrincipal User user,
            @PageableDefault(size = 30) Pageable pageable) {
        return ResponseEntity.ok(installmentService.getOverdueInstallments(user.getStoreId(), pageable));
    }

    @PostMapping("/{installmentId}/pay")
    @Operation(summary = "Collect installment payment")
    public ResponseEntity<InstallmentPlanResponse> recordPayment(
            @AuthenticationPrincipal User user,
            @PathVariable UUID installmentId,
            @Valid @RequestBody RecordInstallmentPaymentRequest request) {
        return ResponseEntity.ok(installmentService.recordPayment(installmentId, request, user));
    }
}
