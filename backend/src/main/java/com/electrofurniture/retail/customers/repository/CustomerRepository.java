package com.electrofurniture.retail.customers.repository;

import com.electrofurniture.retail.customers.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    @Query("SELECT c FROM Customer c WHERE c.store.id = :storeId AND c.deletedAt IS NULL " +
           "AND (:search IS NULL OR LOWER(c.name) LIKE CAST(:search AS text) " +
           "   OR c.phone1 LIKE CAST(:search AS text) " +
           "   OR c.phone2 LIKE CAST(:search AS text))")
    Page<Customer> searchCustomers(@Param("storeId") UUID storeId,
                                   @Param("search") String search,
                                   Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE c.store.id = :storeId AND c.phone1 = :phone AND c.deletedAt IS NULL")
    Optional<Customer> findByStoreIdAndPhone1(@Param("storeId") UUID storeId, @Param("phone") String phone);

    @Query("SELECT c FROM Customer c WHERE c.id = :id AND c.store.id = :storeId AND c.deletedAt IS NULL")
    Optional<Customer> findByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    @Query("SELECT COALESCE(SUM(c.creditBalance), 0) FROM Customer c WHERE c.store.id = :storeId AND c.deletedAt IS NULL AND c.creditBalance > 0")
    java.math.BigDecimal sumReceivables(@Param("storeId") UUID storeId);

    @Query("SELECT c FROM Customer c WHERE c.store.id = :storeId AND c.deletedAt IS NULL AND c.creditBalance > 0 ORDER BY c.creditBalance DESC")
    java.util.List<Customer> findCustomersWithDebt(@Param("storeId") UUID storeId);

    @Query("SELECT c FROM Customer c WHERE c.store.id = :storeId AND c.deletedAt IS NULL ORDER BY c.name ASC")
    java.util.List<Customer> findByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT COUNT(c) FROM Customer c WHERE c.store.id = :storeId AND c.deletedAt IS NULL")
    long countByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT c FROM Customer c WHERE c.store.id = :storeId AND " +
           "(c.updatedAt >= :since OR (c.deletedAt IS NOT NULL AND c.deletedAt >= :since)) " +
           "ORDER BY c.updatedAt ASC")
    Page<Customer> findChangesSince(@Param("storeId") UUID storeId,
                                   @Param("since") java.time.Instant since,
                                   Pageable pageable);
}
