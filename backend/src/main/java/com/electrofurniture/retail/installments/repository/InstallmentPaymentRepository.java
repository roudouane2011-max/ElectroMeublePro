package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.InstallmentPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InstallmentPaymentRepository extends JpaRepository<InstallmentPayment, UUID> {

    @Query("SELECT p FROM InstallmentPayment p WHERE p.plan.id = :planId ORDER BY p.paymentDate DESC")
    List<InstallmentPayment> findByPlanIdOrderByPaymentDateDesc(@Param("planId") UUID planId);

    @Query("SELECT p FROM InstallmentPayment p WHERE p.installment.id = :installmentId")
    List<InstallmentPayment> findByInstallmentId(@Param("installmentId") UUID installmentId);

    boolean existsByTransferReferenceAndVerificationStatusNot(String transferReference, String verificationStatus);

    @Query("SELECT p FROM InstallmentPayment p WHERE p.verificationStatus = :status ORDER BY p.paymentDate DESC")
    List<InstallmentPayment> findByVerificationStatusOrderByPaymentDateDesc(@Param("status") String status);

    @Query("SELECT p FROM InstallmentPayment p WHERE p.plan.sale.store.id = :storeId AND " +
           "(p.updatedAt >= :since OR (p.deletedAt IS NOT NULL AND p.deletedAt >= :since)) " +
           "ORDER BY p.updatedAt ASC")
    Page<InstallmentPayment> findChangesSince(@Param("storeId") UUID storeId,
                                            @Param("since") java.time.Instant since,
                                            Pageable pageable);
}
