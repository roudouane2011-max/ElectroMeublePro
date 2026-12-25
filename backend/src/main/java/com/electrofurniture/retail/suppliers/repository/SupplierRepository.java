package com.electrofurniture.retail.suppliers.repository;

import com.electrofurniture.retail.suppliers.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    @Query("SELECT s FROM Supplier s WHERE s.store.id = :storeId AND s.deletedAt IS NULL " +
           "AND (:search IS NULL OR LOWER(s.name) LIKE CAST(:search AS text) " +
           "   OR LOWER(s.contactName) LIKE CAST(:search AS text) " +
           "   OR s.phone LIKE CAST(:search AS text) " +
           "   OR s.taxId LIKE CAST(:search AS text))")
    Page<Supplier> searchSuppliers(@Param("storeId") UUID storeId,
                                   @Param("search") String search,
                                   Pageable pageable);

    @Query("SELECT s FROM Supplier s WHERE s.id = :id AND s.store.id = :storeId AND s.deletedAt IS NULL")
    Optional<Supplier> findByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    @Query("SELECT s FROM Supplier s WHERE s.store.id = :storeId AND s.taxId = :taxId AND s.deletedAt IS NULL")
    Optional<Supplier> findByStoreIdAndTaxId(@Param("storeId") UUID storeId, @Param("taxId") String taxId);

    @Query("SELECT COALESCE(SUM(s.creditBalance), 0) FROM Supplier s WHERE s.store.id = :storeId AND s.deletedAt IS NULL AND s.creditBalance > 0")
    java.math.BigDecimal sumPayables(@Param("storeId") UUID storeId);
}
