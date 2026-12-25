package com.electrofurniture.retail.customers.controller;

import com.electrofurniture.retail.customers.dto.CustomerDtos.*;
import com.electrofurniture.retail.customers.service.CustomerService;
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
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Customer management and transaction history")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @Operation(summary = "Search customers with pagination")
    public ResponseEntity<Page<CustomerResponse>> searchCustomers(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(customerService.searchCustomers(user.getStoreId(), search, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer by ID")
    public ResponseEntity<CustomerResponse> getCustomer(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(customerService.getCustomer(user.getStoreId(), id));
    }

    @PostMapping
    @Operation(summary = "Create a new customer")
    public ResponseEntity<CustomerResponse> createCustomer(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateCustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customerService.createCustomer(user.getStoreId(), request, user));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update customer details")
    public ResponseEntity<CustomerResponse> updateCustomer(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        return ResponseEntity.ok(customerService.updateCustomer(user.getStoreId(), id, request, user));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete customer (soft-delete)")
    public ResponseEntity<Void> deleteCustomer(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        customerService.deleteCustomer(user.getStoreId(), id, user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/transactions")
    @Operation(summary = "Get customer transaction ledger")
    public ResponseEntity<Page<CustomerTransactionResponse>> getCustomerTransactions(
            @PathVariable UUID id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(customerService.getCustomerTransactions(id, pageable));
    }
}
