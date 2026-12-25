package com.electrofurniture.retail.cash.controller;

import com.electrofurniture.retail.cash.dto.CashDtos.*;
import com.electrofurniture.retail.cash.service.CashRegisterService;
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
@RequestMapping("/api/v1/cash")
@RequiredArgsConstructor
@Tag(name = "Cash Register", description = "Cash drawer operations and shift balancing")
public class CashRegisterController {

    private final CashRegisterService cashRegisterService;

    @PostMapping("/register/open")
    @Operation(summary = "Open cash register session")
    public ResponseEntity<CashRegisterResponse> openRegister(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody OpenRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cashRegisterService.openRegister(user.getStoreId(), request, user));
    }

    @GetMapping("/register/current")
    @Operation(summary = "Get current active cash register session")
    public ResponseEntity<CashRegisterResponse> getCurrentRegister(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(cashRegisterService.getCurrentRegister(user.getStoreId(), user));
    }

    @PostMapping("/register/{id}/close")
    @Operation(summary = "Close cash register session and reconcile balance")
    public ResponseEntity<CashRegisterResponse> closeRegister(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody CloseRegisterRequest request) {
        return ResponseEntity.ok(cashRegisterService.closeRegister(user.getStoreId(), id, request, user));
    }

    @PostMapping("/register/{id}/movement")
    @Operation(summary = "Record deposit or withdrawal from drawer")
    public ResponseEntity<Void> recordMovement(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody CashMovementRequest request) {
        cashRegisterService.recordCashMovement(
                id, request.getTransactionType(), request.getAmount(),
                "MANUAL", null, request.getNotes(), user);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/register/{id}/transactions")
    @Operation(summary = "Get cash register transaction audit log")
    public ResponseEntity<Page<CashTransactionResponse>> getRegisterTransactions(
            @PathVariable UUID id,
            @PageableDefault(size = 30) Pageable pageable) {
        return ResponseEntity.ok(cashRegisterService.getRegisterTransactions(id, pageable));
    }
}
