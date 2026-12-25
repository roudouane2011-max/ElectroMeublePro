package com.electrofurniture.retail.purchases.repository;

import com.electrofurniture.retail.purchases.entity.InvoiceScanCorrection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InvoiceScanCorrectionRepository extends JpaRepository<InvoiceScanCorrection, UUID> {

    @Query("SELECT c FROM InvoiceScanCorrection c WHERE c.invoiceScan.id = :scanId ORDER BY c.correctedAt ASC")
    List<InvoiceScanCorrection> findByScanId(@Param("scanId") UUID scanId);
}
