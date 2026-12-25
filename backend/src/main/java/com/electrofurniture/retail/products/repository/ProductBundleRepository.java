package com.electrofurniture.retail.products.repository;

import com.electrofurniture.retail.products.entity.ProductBundle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductBundleRepository extends JpaRepository<ProductBundle, UUID> {
    List<ProductBundle> findByStoreIdAndActiveTrue(UUID storeId);

    @Query("SELECT b FROM ProductBundle b LEFT JOIN FETCH b.items i LEFT JOIN FETCH i.product WHERE b.id = :id AND b.store.id = :storeId")
    Optional<ProductBundle> findByIdAndStoreIdWithItems(@Param("id") UUID id, @Param("storeId") UUID storeId);
}
