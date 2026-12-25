package com.electrofurniture.retail.customers.repository;

import com.electrofurniture.retail.customers.entity.CustomerTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CustomerTransactionRepository extends JpaRepository<CustomerTransaction, UUID> {

    @Query("SELECT ct FROM CustomerTransaction ct WHERE ct.customer.id = :customerId ORDER BY ct.createdAt DESC")
    Page<CustomerTransaction> findByCustomerId(@Param("customerId") UUID customerId, Pageable pageable);
}
