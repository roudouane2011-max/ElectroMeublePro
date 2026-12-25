package com.electrofurniture.retail.products.repository;

import com.electrofurniture.retail.products.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    @Query("SELECT c FROM Category c WHERE c.store.id = :storeId AND c.deletedAt IS NULL ORDER BY c.sortOrder")
    List<Category> findByStoreIdAndDeletedAtIsNullOrderBySortOrder(@Param("storeId") UUID storeId);

    @Query("SELECT c FROM Category c WHERE c.store.id = :storeId AND c.parent IS NULL AND c.deletedAt IS NULL ORDER BY c.sortOrder")
    List<Category> findByStoreIdAndParentIsNullAndDeletedAtIsNullOrderBySortOrder(@Param("storeId") UUID storeId);
}