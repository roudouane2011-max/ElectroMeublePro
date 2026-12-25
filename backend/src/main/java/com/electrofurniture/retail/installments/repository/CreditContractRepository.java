package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.CreditContract;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CreditContractRepository extends JpaRepository<CreditContract, UUID> {

    Optional<CreditContract> findByContractNumber(String contractNumber);

    List<CreditContract> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    @Query("SELECT c FROM CreditContract c WHERE c.customer.id = :customerId AND c.status IN ('ACTIVE', 'PARTIALLY_PAID', 'OVERDUE')")
    List<CreditContract> findActiveByCustomerId(@Param("customerId") UUID customerId);

    @Query("SELECT COUNT(c) FROM CreditContract c WHERE c.customer.id = :customerId AND c.status IN ('ACTIVE', 'PARTIALLY_PAID', 'OVERDUE')")
    long countActiveByCustomerId(@Param("customerId") UUID customerId);

    @Query("SELECT COALESCE(SUM(c.remainingBalance), 0) FROM CreditContract c WHERE c.customer.id = :customerId AND c.status IN ('ACTIVE', 'PARTIALLY_PAID', 'OVERDUE')")
    BigDecimal sumRemainingBalanceByCustomerId(@Param("customerId") UUID customerId);

    @Query("SELECT c FROM CreditContract c WHERE c.store.id = :storeId " +
           "AND (:status IS NULL OR c.status = :status) " +
           "AND (:search IS NULL OR LOWER(c.contractNumber) LIKE CAST(:search AS text) " +
           "     OR LOWER(c.customer.name) LIKE CAST(:search AS text) " +
           "     OR c.customer.phone1 LIKE CAST(:search AS text)) " +
           "ORDER BY c.createdAt DESC")
    Page<CreditContract> searchContracts(@Param("storeId") UUID storeId,
                                         @Param("status") String status,
                                         @Param("search") String search,
                                         Pageable pageable);

    @Query("SELECT c FROM CreditContract c WHERE c.store.id = :storeId " +
           "AND (c.seller.id = :sellerId OR c.createdBy.id = :sellerId) " +
           "AND (:status IS NULL OR c.status = :status) " +
           "AND (:search IS NULL OR LOWER(c.contractNumber) LIKE CAST(:search AS text) " +
           "     OR LOWER(c.customer.name) LIKE CAST(:search AS text) " +
           "     OR c.customer.phone1 LIKE CAST(:search AS text)) " +
           "ORDER BY c.createdAt DESC")
    Page<CreditContract> searchContractsBySeller(@Param("storeId") UUID storeId,
                                                 @Param("sellerId") UUID sellerId,
                                                 @Param("status") String status,
                                                 @Param("search") String search,
                                                 Pageable pageable);

    @Query("SELECT COUNT(c) FROM CreditContract c WHERE c.store.id = :storeId AND c.status IN ('ACTIVE', 'PARTIALLY_PAID', 'OVERDUE')")
    long countActiveContracts(@Param("storeId") UUID storeId);

    @Query("SELECT COALESCE(SUM(c.remainingBalance), 0) FROM CreditContract c WHERE c.store.id = :storeId AND c.status IN ('ACTIVE', 'PARTIALLY_PAID', 'OVERDUE')")
    BigDecimal sumTotalOutstandingBalance(@Param("storeId") UUID storeId);

    @Query("SELECT COUNT(c) FROM CreditContract c WHERE c.store.id = :storeId AND c.status = 'COMPLETED'")
    long countCompletedContracts(@Param("storeId") UUID storeId);

    @Query(value = "SELECT nextval('credit_contract_seq')", nativeQuery = true)
    long getNextContractSequence();

    @Query("SELECT COUNT(c) FROM CreditContract c WHERE (c.seller.id = :userId OR c.createdBy.id = :userId)")
    long countBySellerOrCreatedBy(@Param("userId") UUID userId);

    @Query("SELECT COALESCE(SUM(c.financedAmount), 0) FROM CreditContract c WHERE (c.seller.id = :userId OR c.createdBy.id = :userId)")
    BigDecimal sumFinancedAmountBySellerOrCreatedBy(@Param("userId") UUID userId);
}
