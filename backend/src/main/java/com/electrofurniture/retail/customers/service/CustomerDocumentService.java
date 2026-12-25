package com.electrofurniture.retail.customers.service;

import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.dto.CustomerDocumentDtos.*;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.entity.CustomerDocument;
import com.electrofurniture.retail.customers.repository.CustomerDocumentRepository;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerDocumentService {

    private final CustomerDocumentRepository documentRepository;
    private final CustomerRepository customerRepository;

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public List<CustomerDocumentResponse> getDocumentsByCustomer(UUID customerId) {
        return documentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toResponse).toList();
    }

    @PreAuthorize("hasAuthority('CUSTOMER_UPDATE') or hasAuthority('CREDIT_CREATE')")
    @Transactional
    public CustomerDocumentResponse uploadDocument(UUID customerId, UploadDocumentRequest request, User currentUser) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        CustomerDocument doc = new CustomerDocument();
        doc.setCustomer(customer);
        doc.setContractId(request.getContractId());
        doc.setDocumentType(request.getDocumentType());
        doc.setFileName(request.getFileName());
        doc.setFilePath(request.getFilePath());
        doc.setFileSizeBytes(request.getFileSizeBytes());
        doc.setStatus("VERIFIED");
        doc.setNotes(request.getNotes());
        doc.setUploadedBy(currentUser);

        doc = documentRepository.save(doc);
        log.info("Document {} uploaded for customer {} by {}", doc.getDocumentType(), customerId, currentUser.getUsername());
        return toResponse(doc);
    }

    @Transactional(readOnly = true)
    public CreditChecklistStatus getChecklistStatus(UUID customerId) {
        Customer c = customerRepository.findById(customerId).orElse(null);
        if (c == null) {
            return CreditChecklistStatus.builder()
                    .completionPercentage(0)
                    .overallStatus("MISSING_REQUIRED")
                    .build();
        }

        boolean personal = c.getName() != null && !c.getName().isBlank() &&
                           c.getPhone1() != null && !c.getPhone1().isBlank() &&
                           c.getAddress() != null && !c.getAddress().isBlank();

        List<CustomerDocument> docs = documentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        boolean hasId = docs.stream().anyMatch(d -> "IDENTITY".equals(d.getDocumentType())) ||
                        (c.getIdDocumentNumber() != null && !c.getIdDocumentNumber().isBlank());
        boolean hasIncome = docs.stream().anyMatch(d -> "INCOME_PROOF".equals(d.getDocumentType())) ||
                            c.getMonthlyIncome() != null;
        boolean hasGuarantor = docs.stream().anyMatch(d -> "GUARANTOR_ID".equals(d.getDocumentType()));
        boolean hasSignedContract = docs.stream().anyMatch(d -> "SIGNED_CONTRACT".equals(d.getDocumentType()));

        int score = 0;
        if (personal) score += 30;
        if (hasId) score += 30;
        if (hasIncome) score += 15;
        if (hasGuarantor) score += 15;
        if (hasSignedContract) score += 10;

        String overall = (score >= 75) ? "COMPLETE" : (score >= 40 ? "OPTIONAL_PENDING" : "MISSING_REQUIRED");

        return CreditChecklistStatus.builder()
                .completionPercentage(score)
                .personalInfoComplete(personal)
                .identityDocumentUploaded(hasId)
                .incomeProofUploaded(hasIncome)
                .guarantorProvided(hasGuarantor)
                .contractSigned(hasSignedContract)
                .overallStatus(overall)
                .build();
    }

    private CustomerDocumentResponse toResponse(CustomerDocument d) {
        return CustomerDocumentResponse.builder()
                .id(d.getId())
                .customerId(d.getCustomerId())
                .contractId(d.getContractId())
                .documentType(d.getDocumentType())
                .fileName(d.getFileName())
                .filePath(d.getFilePath())
                .fileSizeBytes(d.getFileSizeBytes())
                .status(d.getStatus())
                .notes(d.getNotes())
                .uploadedByUsername(d.getUploadedByUsername())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
