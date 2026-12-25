package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.InstallmentPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InstallmentPlanRepository extends JpaRepository<InstallmentPlan, UUID> {

    @Query("SELECT p FROM InstallmentPlan p WHERE p.sale.store.id = :storeId " +
           "AND (:customerId IS NULL OR p.customer.id = :customerId) " +
           "AND (:status IS NULL OR p.status = :status)")
    Page<InstallmentPlan> searchPlans(@Param("storeId") UUID storeId,
                                      @Param("customerId") UUID customerId,
                                      @Param("status") String status,
                                      Pageable pageable);

    @Query("SELECT p FROM InstallmentPlan p WHERE p.sale.id = :saleId")
    Optional<InstallmentPlan> findBySaleId(@Param("saleId") UUID saleId);

    @Query("SELECT p FROM InstallmentPlan p WHERE p.creditContractId = :contractId")
    Optional<InstallmentPlan> findByCreditContractId(@Param("contractId") UUID contractId);
}
