package com.electrofurniture.retail.invoices;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceTemplateRepository extends JpaRepository<InvoiceTemplate, Long> {
    Optional<InvoiceTemplate> findByCode(String code);
    List<InvoiceTemplate> findByActiveTrue();
    List<InvoiceTemplate> findByDocType(String docType);
    Optional<InvoiceTemplate> findByDefaultTemplateTrue();
}
