package com.electrofurniture.retail.installments.controller;

import com.electrofurniture.retail.installments.dto.CreditContractDtos.*;
import com.electrofurniture.retail.installments.service.CreditContractService;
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

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/credit-contracts")
@RequiredArgsConstructor
@Tag(name = "Credit Contracts", description = "Credit and installment contract management")
public class CreditContractController {

    private final CreditContractService creditContractService;

    @GetMapping
    @Operation(summary = "Search credit contracts")
    public ResponseEntity<Page<CreditContractResponse>> searchContracts(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(creditContractService.searchContracts(user.getStoreId(), status, search, pageable, user));
    }

    @GetMapping("/{id}/installments")
    @Operation(summary = "Get installment schedule for a credit contract")
    public ResponseEntity<java.util.List<com.electrofurniture.retail.installments.dto.InstallmentDtos.InstallmentResponse>> getInstallments(
            @PathVariable UUID id) {
        return ResponseEntity.ok(creditContractService.getContractInstallments(id));
    }

    @GetMapping("/ccp-verifications")
    @Operation(summary = "Get pending CCP payments waiting for verification")
    public ResponseEntity<java.util.List<CcpVerificationItemResponse>> getPendingCcpPayments(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(creditContractService.getPendingCcpPayments(user.getStoreId()));
    }

    @PostMapping("/ccp-verifications/{paymentId}")
    @Operation(summary = "Verify or reject a CCP transfer payment")
    public ResponseEntity<CcpVerificationItemResponse> verifyCcpPayment(
            @AuthenticationPrincipal User user,
            @PathVariable UUID paymentId,
            @Valid @RequestBody VerifyCcpPaymentRequest request) {
        return ResponseEntity.ok(creditContractService.verifyCcpPayment(paymentId, request, user));
    }

    @GetMapping("/reminders")
    @Operation(summary = "Get monthly upcoming and overdue installment reminders")
    public ResponseEntity<java.util.List<InstallmentReminderItem>> getReminders(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "3") int leadDays) {
        return ResponseEntity.ok(creditContractService.getReminders(user.getStoreId(), leadDays));
    }

    @GetMapping("/dashboard-stats")
    @Operation(summary = "Get credit and installments dashboard stats")
    public ResponseEntity<CreditDashboardStats> getDashboardStats(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(creditContractService.getDashboardStats(user.getStoreId()));
    }

    @PostMapping
    @Operation(summary = "Create a new credit / installment contract")
    public ResponseEntity<CreditContractResponse> createContract(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateCreditContractRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(creditContractService.createContract(user.getStoreId(), request, user));
    }

    @PostMapping("/{id}/payments")
    @Operation(summary = "Record payment on a credit contract")
    public ResponseEntity<CreditContractResponse> recordPayment(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody RecordContractPaymentRequest request) {
        return ResponseEntity.ok(creditContractService.recordPayment(id, request, user));
    }

    @PostMapping("/{id}/settle-early")
    @Operation(summary = "Early full settlement for a credit contract")
    public ResponseEntity<CreditContractResponse> settleEarly(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody EarlySettlementRequest request) {
        return ResponseEntity.ok(creditContractService.settleEarly(id, request, user));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a credit contract")
    public ResponseEntity<CreditContractResponse> cancelContract(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null && body.containsKey("reason") ? body.get("reason") : "Direct cancellation by manager";
        return ResponseEntity.ok(creditContractService.cancelContract(id, reason, user));
    }
}
