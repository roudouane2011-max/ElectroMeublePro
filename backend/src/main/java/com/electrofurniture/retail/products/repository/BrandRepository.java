package com.electrofurniture.retail.products.repository;

import com.electrofurniture.retail.products.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {
    @Query("SELECT b FROM Brand b WHERE b.store.id = :storeId AND b.active = true")
    List<Brand> findByStoreIdAndActiveTrue(@Param("storeId") UUID storeId);
}