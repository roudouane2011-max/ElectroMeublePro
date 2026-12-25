package com.electrofurniture.retail.expenses.service;

import com.electrofurniture.retail.cash.entity.CashRegister;
import com.electrofurniture.retail.cash.entity.CashTransaction;
import com.electrofurniture.retail.cash.repository.CashRegisterRepository;
import com.electrofurniture.retail.cash.repository.CashTransactionRepository;
import com.electrofurniture.retail.cash.service.CashRegisterService;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.expenses.dto.ExpenseDtos.*;
import com.electrofurniture.retail.expenses.entity.Expense;
import com.electrofurniture.retail.expenses.entity.ExpenseCategory;
import com.electrofurniture.retail.expenses.repository.ExpenseCategoryRepository;
import com.electrofurniture.retail.expenses.repository.ExpenseRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final StoreRepository storeRepository;
    private final CashRegisterService cashRegisterService;
    private final CashRegisterRepository cashRegisterRepository;
    private final CashTransactionRepository cashTransactionRepository;

    @PreAuthorize("hasAuthority('EXPENSE_CREATE')")
    @Transactional
    public ExpenseCategoryResponse createCategory(UUID storeId, CreateExpenseCategoryRequest req) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Optional<ExpenseCategory> existing = categoryRepository.findByStoreIdAndNameAr(storeId, req.getNameAr().trim());
        if (existing.isPresent()) {
            return toCategoryResponse(existing.orElseThrow());
        }

        ExpenseCategory category = new ExpenseCategory();
        category.setStore(store);
        category.setNameAr(req.getNameAr().trim());
        category.setNameFr(req.getNameFr());
        category.setActive(true);

        category = categoryRepository.save(category);
        log.info("Expense category created: {} for store {}", category.getNameAr(), storeId);
        return toCategoryResponse(category);
    }

    @PreAuthorize("hasAuthority('EXPENSE_VIEW')")
    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> listCategories(UUID storeId) {
        return categoryRepository.findActiveByStoreId(storeId).stream()
                .map(this::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @PreAuthorize("hasAuthority('EXPENSE_CREATE')")
    @Transactional
    public ExpenseResponse createExpense(UUID storeId, CreateExpenseRequest req, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        ExpenseCategory category = null;
        if (req.getCategoryId() != null) {
            // Category is optional - expense can exist without a category
            category = categoryRepository.findById(req.getCategoryId()).orElse(null);
        }

        String paymentMethod = req.getPaymentMethod() != null ? req.getPaymentMethod().toUpperCase() : "CASH";

        Expense expense = new Expense();
        expense.setStore(store);
        expense.setCategory(category);
        expense.setDescription(req.getDescription());
        expense.setAmount(req.getAmount());
        expense.setPaymentMethod(paymentMethod);
        expense.setReference(req.getReference());
        expense.setExpenseDate(req.getExpenseDate() != null ? req.getExpenseDate() : LocalDate.now());
        expense.setCreatedBy(currentUser);

        expense = expenseRepository.save(expense);

        // If paid in CASH and there is an active cash register, record the outflow
        if ("CASH".equals(paymentMethod)) {
            Optional<CashRegister> openReg = cashRegisterService.findOpenRegisterForStore(storeId, currentUser.getId());
            if (openReg.isPresent()) {
                CashRegister reg = openReg.orElseThrow();
                CashTransaction tx = new CashTransaction();
                tx.setRegister(reg);
                tx.setTransactionType("EXPENSE");
                tx.setAmount(req.getAmount().negate());
                tx.setReferenceType("EXPENSE");
                tx.setReferenceId(expense.getId());
                tx.setNotes("Expense: " + req.getDescription());
                tx.setCreatedBy(currentUser);
                cashTransactionRepository.save(tx);

                reg.setExpectedBalance(reg.getExpectedBalance().subtract(req.getAmount()));
                cashRegisterRepository.save(reg);
                log.info("Recorded cash register expense of {} DZD from drawer {}", req.getAmount(), reg.getId());
            }
        }

        log.info("Expense recorded: {} [{} DZD] by {}", expense.getId(), expense.getAmount(), currentUser.getUsername());
        return toExpenseResponse(expense);
    }

    @PreAuthorize("hasAuthority('EXPENSE_VIEW')")
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> searchExpenses(
            UUID storeId, UUID categoryId, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        return expenseRepository.searchExpenses(storeId, categoryId, startDate, endDate, pageable)
                .map(this::toExpenseResponse);
    }

    @PreAuthorize("hasAuthority('EXPENSE_VIEW')")
    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(UUID storeId, UUID expenseId) {
        Expense expense = expenseRepository.findByIdAndStoreId(expenseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", expenseId));
        return toExpenseResponse(expense);
    }

    @PreAuthorize("hasAuthority('EXPENSE_CREATE')")
    @Transactional
    public void deleteExpense(UUID storeId, UUID expenseId, User currentUser) {
        Expense expense = expenseRepository.findByIdAndStoreId(expenseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", expenseId));

        expense.setDeletedAt(Instant.now());
        expense.setDeletedBy(currentUser);
        expenseRepository.save(expense);
        log.info("Expense soft-deleted: {} by {}", expenseId, currentUser.getUsername());
    }

    public BigDecimal getTotalExpenses(UUID storeId, LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null) {
            return expenseRepository.sumExpensesBetween(storeId, startDate, endDate);
        }
        return expenseRepository.sumAllExpenses(storeId);
    }

    public ExpenseCategoryResponse toCategoryResponse(ExpenseCategory c) {
        return ExpenseCategoryResponse.builder()
                .id(c.getId())
                .nameAr(c.getNameAr())
                .nameFr(c.getNameFr())
                .active(c.isActive())
                .build();
    }

    public ExpenseResponse toExpenseResponse(Expense e) {
        return ExpenseResponse.builder()
                .id(e.getId())
                .storeId(e.getStoreId())
                .categoryId(e.getCategoryId())
                .categoryNameAr(e.getCategoryNameAr())
                .categoryNameFr(e.getCategoryNameFr())
                .description(e.getDescription())
                .amount(e.getAmount())
                .paymentMethod(e.getPaymentMethod())
                .reference(e.getReference())
                .expenseDate(e.getExpenseDate())
                .createdByUsername(e.getCreatedByUsername())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
