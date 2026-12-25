package com.electrofurniture.retail.products.repository;

import com.electrofurniture.retail.products.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @Query("SELECT p FROM Product p WHERE p.store.id = :storeId AND p.deletedAt IS NULL")
    Page<Product> findByStoreIdAndDeletedAtIsNull(@Param("storeId") UUID storeId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.store.id = :storeId AND p.deletedAt IS NULL " +
           "AND (LOWER(p.nameAr) LIKE CAST(:search AS text) " +
           "   OR LOWER(p.nameFr) LIKE CAST(:search AS text) " +
           "   OR LOWER(p.sku) LIKE CAST(:search AS text) " +
           "   OR LOWER(p.barcode) LIKE CAST(:search AS text))")
    Page<Product> searchByStore(@Param("storeId") UUID storeId,
                                @Param("search") String search,
                                Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.barcode = :barcode AND p.store.id = :storeId AND p.deletedAt IS NULL")
    Optional<Product> findByBarcodeAndStoreIdAndDeletedAtIsNull(@Param("barcode") String barcode, @Param("storeId") UUID storeId);

    @Query("SELECT p FROM Product p WHERE p.sku = :sku AND p.store.id = :storeId AND p.deletedAt IS NULL")
    Optional<Product> findBySkuAndStoreIdAndDeletedAtIsNull(@Param("sku") String sku, @Param("storeId") UUID storeId);

    @Query("SELECT COUNT(p) > 0 FROM Product p WHERE p.sku = :sku AND p.store.id = :storeId AND p.deletedAt IS NULL")
    boolean existsBySkuAndStoreIdAndDeletedAtIsNull(@Param("sku") String sku, @Param("storeId") UUID storeId);

    @Query("SELECT p FROM Product p WHERE p.store.id = :storeId AND p.deletedAt IS NULL " +
           "AND p.category.id = :categoryId")
    Page<Product> findByStoreAndCategory(@Param("storeId") UUID storeId,
                                         @Param("categoryId") UUID categoryId,
                                         Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.store.id = :storeId AND p.deletedAt IS NULL")
    java.util.List<Product> findByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.store.id = :storeId AND p.deletedAt IS NULL")
    long countByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT p FROM Product p WHERE p.store.id = :storeId AND " +
           "(p.updatedAt >= :since OR (p.deletedAt IS NOT NULL AND p.deletedAt >= :since)) " +
           "ORDER BY p.updatedAt ASC")
    Page<Product> findChangesSince(@Param("storeId") UUID storeId,
                                  @Param("since") java.time.Instant since,
                                  Pageable pageable);
}