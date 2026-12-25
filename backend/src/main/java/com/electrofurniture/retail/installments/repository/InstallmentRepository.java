package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.Installment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface InstallmentRepository extends JpaRepository<Installment, UUID> {

    @Query("SELECT i FROM Installment i WHERE i.dueDate <= :targetDate AND i.status IN ('DUE', 'PARTIAL', 'OVERDUE') ORDER BY i.dueDate ASC")
    List<Installment> findUpcomingAndOverdueInstallments(@Param("targetDate") LocalDate targetDate);

    @Query("SELECT i FROM Installment i WHERE i.plan.id = :planId ORDER BY i.installmentNumber ASC")
    List<Installment> findByPlanIdOrderByInstallmentNumberAsc(@Param("planId") UUID planId);

    @Query("SELECT i FROM Installment i WHERE i.plan.sale.store.id = :storeId " +
           "AND i.dueDate < :currentDate AND i.status IN ('DUE', 'PARTIAL', 'OVERDUE') " +
           "ORDER BY i.dueDate ASC")
    Page<Installment> findOverdueInstallments(@Param("storeId") UUID storeId,
                                             @Param("currentDate") LocalDate currentDate,
                                             Pageable pageable);

    @Query("SELECT COUNT(i) FROM Installment i WHERE i.plan.sale.store.id = :storeId " +
           "AND i.dueDate < :currentDate AND i.status IN ('DUE', 'PARTIAL', 'OVERDUE')")
    long countOverdueInstallments(@Param("storeId") UUID storeId, @Param("currentDate") LocalDate currentDate);

    @Query("SELECT COALESCE(SUM(i.amountDue - i.amountPaid), 0) FROM Installment i " +
           "WHERE i.plan.sale.store.id = :storeId AND i.dueDate < :currentDate AND i.status IN ('DUE', 'PARTIAL', 'OVERDUE')")
    java.math.BigDecimal sumOverdueAmount(@Param("storeId") UUID storeId, @Param("currentDate") LocalDate currentDate);

    @Query("SELECT i FROM Installment i WHERE i.plan.customer.id = :customerId " +
           "AND i.status IN ('DUE', 'PARTIAL', 'OVERDUE') ORDER BY i.dueDate ASC")
    List<Installment> findUnpaidInstallmentsByCustomer(@Param("customerId") UUID customerId);

    @Query("SELECT COUNT(i) FROM Installment i WHERE i.plan.sale.store.id = :storeId " +
           "AND i.dueDate BETWEEN :startDate AND :endDate AND i.status IN ('DUE', 'PARTIAL')")
    long countDueBetween(@Param("storeId") UUID storeId,
                         @Param("startDate") LocalDate startDate,
                         @Param("endDate") LocalDate endDate);

    default long countOverdue(UUID storeId, LocalDate currentDate) {
        return countOverdueInstallments(storeId, currentDate);
    }

    @Query("SELECT i FROM Installment i WHERE i.plan.sale.store.id = :storeId AND " +
           "(i.updatedAt >= :since OR (i.deletedAt IS NOT NULL AND i.deletedAt >= :since)) " +
           "ORDER BY i.updatedAt ASC")
    Page<Installment> findChangesSince(@Param("storeId") UUID storeId,
                                      @Param("since") java.time.Instant since,
                                      Pageable pageable);
}

