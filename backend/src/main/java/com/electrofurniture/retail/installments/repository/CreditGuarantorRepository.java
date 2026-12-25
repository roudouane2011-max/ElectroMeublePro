package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.CreditGuarantor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CreditGuarantorRepository extends JpaRepository<CreditGuarantor, UUID> {
    List<CreditGuarantor> findByContractId(UUID contractId);
}
