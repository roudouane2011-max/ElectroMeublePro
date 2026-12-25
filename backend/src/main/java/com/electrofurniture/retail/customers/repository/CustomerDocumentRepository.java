package com.electrofurniture.retail.customers.repository;

import com.electrofurniture.retail.customers.entity.CustomerDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerDocumentRepository extends JpaRepository<CustomerDocument, UUID> {
    List<CustomerDocument> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<CustomerDocument> findByContractIdOrderByCreatedAtDesc(UUID contractId);
    long countByCustomerIdAndStatus(UUID customerId, String status);
}
