package com.electrofurniture.retail.expenses.repository;

import com.electrofurniture.retail.expenses.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    @Query("SELECT e FROM Expense e WHERE e.id = :id AND e.store.id = :storeId AND e.deletedAt IS NULL")
    Optional<Expense> findByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    @Query("SELECT e FROM Expense e WHERE e.store.id = :storeId " +
           "AND (:categoryId IS NULL OR e.category.id = :categoryId) " +
           "AND (:startDate IS NULL OR e.expenseDate >= :startDate) " +
           "AND (:endDate IS NULL OR e.expenseDate <= :endDate) " +
           "AND e.deletedAt IS NULL " +
           "ORDER BY e.expenseDate DESC, e.createdAt DESC")
    Page<Expense> searchExpenses(
            @Param("storeId") UUID storeId,
            @Param("categoryId") UUID categoryId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.store.id = :storeId " +
           "AND e.expenseDate >= :startDate AND e.expenseDate <= :endDate " +
           "AND e.deletedAt IS NULL")
    BigDecimal sumExpensesBetween(
            @Param("storeId") UUID storeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.store.id = :storeId " +
           "AND e.deletedAt IS NULL")
    BigDecimal sumAllExpenses(@Param("storeId") UUID storeId);

    @Query("SELECT COALESCE(e.category.nameAr, 'عام'), SUM(e.amount) FROM Expense e " +
           "WHERE e.store.id = :storeId AND e.deletedAt IS NULL " +
           "AND e.expenseDate >= :startDate AND e.expenseDate <= :endDate " +
           "GROUP BY COALESCE(e.category.nameAr, 'عام') ORDER BY SUM(e.amount) DESC")
    java.util.List<Object[]> sumExpensesByCategoryBetween(
            @Param("storeId") UUID storeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COALESCE(e.category.nameAr, 'عام'), SUM(e.amount) FROM Expense e " +
           "WHERE e.store.id = :storeId AND e.deletedAt IS NULL " +
           "GROUP BY COALESCE(e.category.nameAr, 'عام') ORDER BY SUM(e.amount) DESC")
    java.util.List<Object[]> sumAllExpensesByCategory(@Param("storeId") UUID storeId);
}
