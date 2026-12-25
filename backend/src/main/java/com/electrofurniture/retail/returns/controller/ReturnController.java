package com.electrofurniture.retail.returns.controller;

import com.electrofurniture.retail.returns.dto.ReturnDtos.*;
import com.electrofurniture.retail.returns.service.ReturnService;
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
@RequestMapping("/api/v1/returns")
@RequiredArgsConstructor
@Tag(name = "Returns", description = "Sale returns, stock restoration, and refund processing")
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    @Operation(summary = "Create a return for a confirmed sale")
    public ResponseEntity<ReturnResponse> createReturn(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateReturnRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(returnService.createReturn(user.getStoreId(), request, user));
    }

    @GetMapping
    @Operation(summary = "Search returns")
    public ResponseEntity<Page<ReturnResponse>> searchReturns(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID saleId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(returnService.searchReturns(user.getStoreId(), saleId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get return details")
    public ResponseEntity<ReturnResponse> getReturn(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(returnService.getReturn(user.getStoreId(), id));
    }
}