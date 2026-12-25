package com.electrofurniture.retail.suppliers.repository;

import com.electrofurniture.retail.suppliers.entity.SupplierTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SupplierTransactionRepository extends JpaRepository<SupplierTransaction, UUID> {

    @Query("SELECT st FROM SupplierTransaction st WHERE st.supplier.id = :supplierId ORDER BY st.createdAt DESC")
    Page<SupplierTransaction> findBySupplierId(@Param("supplierId") UUID supplierId, Pageable pageable);
}
