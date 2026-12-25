package com.electrofurniture.retail.suppliers.repository;

import com.electrofurniture.retail.suppliers.entity.SupplierProductAlias;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierProductAliasRepository extends JpaRepository<SupplierProductAlias, UUID> {

    @Query("SELECT a FROM SupplierProductAlias a WHERE a.supplier.id = :supplierId AND a.supplierReference = :reference")
    Optional<SupplierProductAlias> findBySupplierIdAndReference(@Param("supplierId") UUID supplierId, @Param("reference") String reference);
}
