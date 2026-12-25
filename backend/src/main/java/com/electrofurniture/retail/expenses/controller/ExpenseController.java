package com.electrofurniture.retail.expenses.controller;

import com.electrofurniture.retail.expenses.dto.ExpenseDtos.*;
import com.electrofurniture.retail.expenses.service.ExpenseService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Operational expenses, rent, utilities, freight and cash drawer outflow")
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping("/categories")
    @Operation(summary = "List all active expense categories")
    public ResponseEntity<List<ExpenseCategoryResponse>> listCategories(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(expenseService.listCategories(user.getStoreId()));
    }

    @PostMapping("/categories")
    @Operation(summary = "Create an expense category")
    public ResponseEntity<ExpenseCategoryResponse> createCategory(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateExpenseCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.createCategory(user.getStoreId(), request));
    }

    @GetMapping
    @Operation(summary = "Search expenses with filters and pagination")
    public ResponseEntity<Page<ExpenseResponse>> searchExpenses(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(expenseService.searchExpenses(
                user.getStoreId(), categoryId, startDate, endDate, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get expense details by ID")
    public ResponseEntity<ExpenseResponse> getExpense(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {

        return ResponseEntity.ok(expenseService.getExpense(user.getStoreId(), id));
    }

    @PostMapping
    @Operation(summary = "Record a new operational expense")
    public ResponseEntity<ExpenseResponse> createExpense(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateExpenseRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.createExpense(user.getStoreId(), request, user));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete an expense")
    public ResponseEntity<Void> deleteExpense(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {

        expenseService.deleteExpense(user.getStoreId(), id, user);
        return ResponseEntity.noContent().build();
    }
}
