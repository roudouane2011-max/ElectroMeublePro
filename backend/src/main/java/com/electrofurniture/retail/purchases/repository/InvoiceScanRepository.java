package com.electrofurniture.retail.purchases.repository;

import com.electrofurniture.retail.purchases.entity.InvoiceScan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceScanRepository extends JpaRepository<InvoiceScan, UUID> {

    Optional<InvoiceScan> findByImageSha256(String imageSha256);

    @Query("SELECT s FROM InvoiceScan s WHERE s.supplier.id = :supplierId ORDER BY s.createdAt DESC")
    Page<InvoiceScan> findBySupplierId(@Param("supplierId") UUID supplierId, Pageable pageable);

    @Query("SELECT s FROM InvoiceScan s ORDER BY s.createdAt DESC")
    Page<InvoiceScan> findAllOrdered(Pageable pageable);
}
