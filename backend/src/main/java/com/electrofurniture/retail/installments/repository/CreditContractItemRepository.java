package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.CreditContractItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CreditContractItemRepository extends JpaRepository<CreditContractItem, UUID> {
    List<CreditContractItem> findByContractId(UUID contractId);
}
