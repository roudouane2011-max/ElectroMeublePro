package com.electrofurniture.retail.customers.service;

import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.dto.CustomerDtos.*;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.entity.CustomerTransaction;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.customers.repository.CustomerTransactionRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerTransactionRepository customerTransactionRepository;
    private final StoreRepository storeRepository;

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<CustomerResponse> searchCustomers(UUID storeId, String search, Pageable pageable) {
        String pattern = (search == null || search.trim().isBlank()) ? null : ("%" + search.trim().toLowerCase() + "%");
        return customerRepository.searchCustomers(storeId, pattern, pageable).map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW')")
    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(UUID storeId, UUID customerId) {
        Customer customer = customerRepository.findByIdAndStoreId(customerId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        return toResponse(customer);
    }

    @PreAuthorize("hasAuthority('CUSTOMER_CREATE')")
    @Transactional
    public CustomerResponse createCustomer(UUID storeId, CreateCustomerRequest request, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Customer customer = new Customer();
        customer.setStore(store);
        customer.setName(request.getName());
        customer.setPhone1(request.getPhone1());
        customer.setPhone2(request.getPhone2());
        customer.setAddress(request.getAddress());
        customer.setCity(request.getCity());
        customer.setNotes(request.getNotes());
        customer.setCreditLimit(request.getCreditLimit() != null ? request.getCreditLimit() : BigDecimal.ZERO);
        customer.setCreditBalance(BigDecimal.ZERO);
        customer.setCreatedBy(currentUser);

        // Extended credit fields (Fix B6)
        if (request.getCustomerType() != null) customer.setCustomerType(request.getCustomerType());
        if (request.getWilaya() != null) customer.setWilaya(request.getWilaya());
        if (request.getMunicipality() != null) customer.setMunicipality(request.getMunicipality());
        if (request.getEmail() != null) customer.setEmail(request.getEmail());
        if (request.getIdDocumentType() != null) customer.setIdDocumentType(request.getIdDocumentType());
        if (request.getIdDocumentNumber() != null) customer.setIdDocumentNumber(request.getIdDocumentNumber());
        if (request.getProfession() != null) customer.setProfession(request.getProfession());
        if (request.getEmployer() != null) customer.setEmployer(request.getEmployer());
        if (request.getMonthlyIncome() != null) customer.setMonthlyIncome(request.getMonthlyIncome());

        customer = customerRepository.save(customer);
        log.info("Customer created: {} [{}] type={} by {}",
                customer.getName(), customer.getId(), customer.getCustomerType(), currentUser.getUsername());
        return toResponse(customer);
    }

    @PreAuthorize("hasAuthority('CUSTOMER_EDIT')")
    @Transactional
    public CustomerResponse updateCustomer(UUID storeId, UUID customerId, UpdateCustomerRequest request, User currentUser) {
        Customer customer = customerRepository.findByIdAndStoreId(customerId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        customer.setName(request.getName());
        customer.setPhone1(request.getPhone1());
        customer.setPhone2(request.getPhone2());
        customer.setAddress(request.getAddress());
        customer.setCity(request.getCity());
        customer.setNotes(request.getNotes());
        if (request.getCreditLimit() != null) customer.setCreditLimit(request.getCreditLimit());

        customer = customerRepository.save(customer);
        return toResponse(customer);
    }

    @PreAuthorize("hasAuthority('CUSTOMER_DELETE')")
    @Transactional
    public void deleteCustomer(UUID storeId, UUID customerId, User currentUser) {
        Customer customer = customerRepository.findByIdAndStoreId(customerId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        customer.setDeletedAt(Instant.now());
        customer.setDeletedBy(currentUser);
        customerRepository.save(customer);
    }

    @Transactional
    public void updateBalanceAndRecordTransaction(
            UUID customerId, String transactionType, BigDecimal amount,
            String reference, UUID referenceId, String note, User currentUser) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        customer.setCreditBalance(customer.getCreditBalance().add(amount));
        customerRepository.save(customer);

        CustomerTransaction tx = new CustomerTransaction();
        tx.setCustomer(customer);
        tx.setTransactionType(transactionType);
        tx.setAmount(amount);
        tx.setReference(reference);
        tx.setReferenceId(referenceId);
        tx.setNote(note);
        tx.setCreatedBy(currentUser);
        customerTransactionRepository.save(tx);
    }

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW')")
    @Transactional(readOnly = true)
    public Page<CustomerTransactionResponse> getCustomerTransactions(UUID customerId, Pageable pageable) {
        return customerTransactionRepository.findByCustomerId(customerId, pageable)
                .map(tx -> CustomerTransactionResponse.builder()
                        .id(tx.getId())
                        .customerId(tx.getCustomerId())
                        .transactionType(tx.getTransactionType())
                        .amount(tx.getAmount())
                        .reference(tx.getReference())
                        .referenceId(tx.getReferenceId())
                        .note(tx.getNote())
                        .createdByUsername(tx.getCreatedByUsername())
                        .createdAt(tx.getCreatedAt())
                        .build());
    }

    public CustomerResponse toResponse(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .storeId(customer.getStoreId())
                .name(customer.getName())
                .phone1(customer.getPhone1())
                .phone2(customer.getPhone2())
                .address(customer.getAddress())
                .city(customer.getCity())
                .notes(customer.getNotes())
                .creditLimit(customer.getCreditLimit())
                .creditBalance(customer.getCreditBalance())
                .createdAt(customer.getCreatedAt())
                .customerType(customer.getCustomerType())
                .wilaya(customer.getWilaya())
                .municipality(customer.getMunicipality())
                .email(customer.getEmail())
                .idDocumentType(customer.getIdDocumentType())
                .idDocumentNumber(customer.getIdDocumentNumber())
                .profession(customer.getProfession())
                .employer(customer.getEmployer())
                .monthlyIncome(customer.getMonthlyIncome())
                .creditFileCompletionPct(computeCreditFileCompletion(customer))
                .build();
    }

    /**
     * Credit file completion score (0-100).
     * Simple heuristic: basic info + ID document + employer info.
     */
    private Integer computeCreditFileCompletion(Customer c) {
        int score = 0;
        int total = 5;
        if (c.getName() != null && !c.getName().isBlank()) score++;
        if (c.getPhone1() != null && !c.getPhone1().isBlank()) score++;
        if (c.getIdDocumentType() != null && !c.getIdDocumentType().isBlank()) score++;
        if (c.getIdDocumentNumber() != null && !c.getIdDocumentNumber().isBlank()) score++;
        if (c.getEmployer() != null || c.getProfession() != null) score++;
        return (int) Math.round(score * 100.0 / total);
    }
}