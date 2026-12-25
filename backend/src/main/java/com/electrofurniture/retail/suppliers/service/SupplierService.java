package com.electrofurniture.retail.suppliers.service;

import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.suppliers.dto.SupplierDtos.*;
import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.suppliers.entity.SupplierTransaction;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
import com.electrofurniture.retail.suppliers.repository.SupplierTransactionRepository;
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
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final SupplierTransactionRepository supplierTransactionRepository;
    private final StoreRepository storeRepository;

    @PreAuthorize("hasAuthority('SUPPLIER_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<SupplierResponse> searchSuppliers(UUID storeId, String search, Pageable pageable) {
        String pattern = (search == null || search.trim().isBlank()) ? null : ("%" + search.trim().toLowerCase() + "%");
        return supplierRepository.searchSuppliers(storeId, pattern, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('SUPPLIER_VIEW')")
    @Transactional(readOnly = true)
    public SupplierResponse getSupplier(UUID storeId, UUID supplierId) {
        Supplier supplier = supplierRepository.findByIdAndStoreId(supplierId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));
        return toResponse(supplier);
    }

    @PreAuthorize("hasAuthority('SUPPLIER_CREATE')")
    @Transactional
    public SupplierResponse createSupplier(UUID storeId, CreateSupplierRequest request, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Supplier supplier = new Supplier();
        supplier.setStore(store);
        supplier.setName(request.getName());
        supplier.setContactName(request.getContactName());
        supplier.setPhone(request.getPhone());
        supplier.setEmail(request.getEmail());
        supplier.setAddress(request.getAddress());
        supplier.setTaxId(request.getTaxId());
        supplier.setCreditBalance(BigDecimal.ZERO);
        supplier.setActive(true);

        supplier = supplierRepository.save(supplier);
        log.info("Supplier created: {} [{}] by {}", supplier.getName(), supplier.getId(), currentUser.getUsername());
        return toResponse(supplier);
    }

    @PreAuthorize("hasAuthority('SUPPLIER_EDIT')")
    @Transactional
    public SupplierResponse updateSupplier(UUID storeId, UUID supplierId, UpdateSupplierRequest request, User currentUser) {
        Supplier supplier = supplierRepository.findByIdAndStoreId(supplierId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));

        supplier.setName(request.getName());
        supplier.setContactName(request.getContactName());
        supplier.setPhone(request.getPhone());
        supplier.setEmail(request.getEmail());
        supplier.setAddress(request.getAddress());
        supplier.setTaxId(request.getTaxId());
        if (request.getActive() != null) {
            supplier.setActive(request.getActive());
        }

        supplier = supplierRepository.save(supplier);
        return toResponse(supplier);
    }

    @PreAuthorize("hasAuthority('SUPPLIER_DELETE')")
    @Transactional
    public void deleteSupplier(UUID storeId, UUID supplierId, User currentUser) {
        Supplier supplier = supplierRepository.findByIdAndStoreId(supplierId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));

        supplier.setDeletedAt(Instant.now());
        supplier.setDeletedBy(currentUser);
        supplier.setActive(false);
        supplierRepository.save(supplier);
        log.info("Supplier soft-deleted: {} by {}", supplierId, currentUser.getUsername());
    }

    @Transactional
    public void updateBalanceAndRecordTransaction(
            UUID supplierId, String transactionType, BigDecimal amount,
            String reference, UUID referenceId, String note, User currentUser) {

        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));

        // Positive amount increases payable/debt owed to supplier, negative decreases it
        supplier.setCreditBalance(supplier.getCreditBalance().add(amount));
        supplierRepository.save(supplier);

        SupplierTransaction tx = new SupplierTransaction();
        tx.setSupplier(supplier);
        tx.setTransactionType(transactionType);
        tx.setAmount(amount);
        tx.setReference(reference);
        tx.setReferenceId(referenceId);
        tx.setNote(note);
        tx.setCreatedBy(currentUser);
        supplierTransactionRepository.save(tx);
    }

    @PreAuthorize("hasAuthority('SUPPLIER_VIEW')")
    @Transactional(readOnly = true)
    public Page<SupplierTransactionResponse> getSupplierTransactions(UUID supplierId, Pageable pageable) {
        return supplierTransactionRepository.findBySupplierId(supplierId, pageable)
                .map(tx -> SupplierTransactionResponse.builder()
                        .id(tx.getId())
                        .supplierId(tx.getSupplierId())
                        .transactionType(tx.getTransactionType())
                        .amount(tx.getAmount())
                        .reference(tx.getReference())
                        .referenceId(tx.getReferenceId())
                        .note(tx.getNote())
                        .createdByUsername(tx.getCreatedByUsername())
                        .createdAt(tx.getCreatedAt())
                        .build());
    }

    public SupplierResponse toResponse(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .storeId(supplier.getStoreId())
                .name(supplier.getName())
                .contactName(supplier.getContactName())
                .phone(supplier.getPhone())
                .email(supplier.getEmail())
                .address(supplier.getAddress())
                .taxId(supplier.getTaxId())
                .creditBalance(supplier.getCreditBalance())
                .active(supplier.isActive())
                .createdAt(supplier.getCreatedAt())
                .build();
    }
}
