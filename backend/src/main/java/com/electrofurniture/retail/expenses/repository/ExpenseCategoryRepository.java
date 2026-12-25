package com.electrofurniture.retail.expenses.repository;

import com.electrofurniture.retail.expenses.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    @Query("SELECT c FROM ExpenseCategory c WHERE c.store.id = :storeId AND c.active = true ORDER BY c.nameAr ASC")
    List<ExpenseCategory> findActiveByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT c FROM ExpenseCategory c WHERE c.store.id = :storeId AND c.nameAr = :nameAr")
    Optional<ExpenseCategory> findByStoreIdAndNameAr(@Param("storeId") UUID storeId, @Param("nameAr") String nameAr);
}
