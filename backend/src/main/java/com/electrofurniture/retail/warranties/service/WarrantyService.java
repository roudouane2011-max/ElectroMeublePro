package com.electrofurniture.retail.warranties.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.warranties.dto.WarrantyDtos.*;
import com.electrofurniture.retail.warranties.entity.Warranty;
import com.electrofurniture.retail.warranties.entity.WarrantyClaim;
import com.electrofurniture.retail.warranties.repository.WarrantyClaimRepository;
import com.electrofurniture.retail.warranties.repository.WarrantyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WarrantyService {

    private final WarrantyRepository warrantyRepository;
    private final WarrantyClaimRepository claimRepository;
    private final ProductRepository productRepository;
    private final ProductSerialNumberRepository serialNumberRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final SupplierRepository supplierRepository;

    @PreAuthorize("hasAuthority('WARRANTY_VIEW')")
    @Transactional(readOnly = true)
    public Page<WarrantyResponse> searchWarranties(
            UUID storeId, UUID customerId, String status, Pageable pageable) {
        return warrantyRepository.searchWarranties(storeId, customerId, status, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('WARRANTY_VIEW')")
    @Transactional(readOnly = true)
    public WarrantyResponse getWarranty(UUID warrantyId) {
        Warranty warranty = warrantyRepository.findById(warrantyId)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", warrantyId));
        return toResponse(warranty);
    }

    @PreAuthorize("hasAuthority('WARRANTY_VIEW')")
    @Transactional(readOnly = true)
    public WarrantyCheckResponse checkWarrantyStatus(String serialNumber) {
        if (serialNumber == null || serialNumber.isBlank()) {
            return WarrantyCheckResponse.builder().found(false).valid(false).build();
        }

        Optional<Warranty> opt = warrantyRepository.findBySerialNumberString(serialNumber.trim());
        if (opt.isEmpty()) {
            return WarrantyCheckResponse.builder()
                    .found(false)
                    .valid(false)
                    .serialNumber(serialNumber)
                    .build();
        }

        Warranty w = opt.orElseThrow(); // opt.isEmpty() check above guarantees presence
        LocalDate now = LocalDate.now();
        boolean valid = "ACTIVE".equals(w.getStatus()) && !now.isAfter(w.getEndDate());
        long daysRemaining = valid ? ChronoUnit.DAYS.between(now, w.getEndDate()) : 0;

        return WarrantyCheckResponse.builder()
                .found(true)
                .valid(valid)
                .serialNumber(serialNumber)
                .productName(w.getProductName())
                .productSku(w.getProductSku())
                .customerName(w.getCustomerName())
                .startDate(w.getStartDate())
                .endDate(w.getEndDate())
                .daysRemaining(Math.max(0, daysRemaining))
                .status(w.getStatus())
                .warrantyId(w.getId())
                .build();
    }

    @PreAuthorize("hasAuthority('WARRANTY_MANAGE')")
    @Transactional
    public WarrantyResponse createWarranty(UUID storeId, CreateWarrantyRequest req, User currentUser) {
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", req.getProductId()));
        if (!product.getStore().getId().equals(storeId)) {
            throw new BusinessException("INVALID_PRODUCT", "Product does not belong to this store");
        }

        ProductSerialNumber serialNumber = null;
        if (req.getSerialNumberId() != null) {
            serialNumber = serialNumberRepository.findById(req.getSerialNumberId())
                    .orElseThrow(() -> new ResourceNotFoundException("ProductSerialNumber", req.getSerialNumberId()));
        }

        Customer customer = null;
        if (req.getCustomerId() != null) {
            customer = customerRepository.findByIdAndStoreId(req.getCustomerId(), storeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer", req.getCustomerId()));
        }

        Sale sale = null;
        if (req.getSaleId() != null) {
            sale = saleRepository.findById(req.getSaleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sale", req.getSaleId()));
        }

        LocalDate startDate = req.getStartDate() != null ? req.getStartDate() : LocalDate.now();
        LocalDate endDate = startDate.plusMonths(req.getDurationMonths());

        Warranty warranty = new Warranty();
        warranty.setProduct(product);
        warranty.setSerialNumber(serialNumber);
        warranty.setCustomer(customer);
        warranty.setSale(sale);
        warranty.setStartDate(startDate);
        warranty.setEndDate(endDate);
        warranty.setDurationMonths(req.getDurationMonths());
        warranty.setTerms(req.getTerms() != null ? req.getTerms() : "Standard Algerian Manufacturer Warranty");
        warranty.setStatus("ACTIVE");

        warranty = warrantyRepository.save(warranty);
        log.info("Warranty created: {} for product {} by {}", warranty.getId(), product.getSku(), currentUser.getUsername());
        return toResponse(warranty);
    }

    @PreAuthorize("hasAuthority('WARRANTY_MANAGE')")
    @Transactional
    public WarrantyClaimResponse createClaim(UUID warrantyId, CreateWarrantyClaimRequest req, User currentUser) {
        Warranty warranty = warrantyRepository.findById(warrantyId)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", warrantyId));

        if ("CANCELLED".equals(warranty.getStatus())) {
            throw new BusinessException("WARRANTY_CANCELLED", "Cannot submit claim on cancelled warranty");
        }

        Supplier supplier = null;
        if (req.getSupplierId() != null) {
            // Supplier is optional on a warranty claim - may not be known at creation time
            supplier = supplierRepository.findById(req.getSupplierId()).orElse(null);
        }

        String claimNumber = "CLM-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        WarrantyClaim claim = new WarrantyClaim();
        claim.setWarranty(warranty);
        claim.setCustomer(warranty.getCustomer());
        claim.setClaimNumber(claimNumber);
        claim.setClaimDate(req.getClaimDate() != null ? req.getClaimDate() : LocalDate.now());
        claim.setProblemDescription(req.getProblemDescription());
        claim.setDeviceCondition(req.getDeviceCondition());
        claim.setSupplier(supplier);
        claim.setRepairCenter(req.getRepairCenter());
        claim.setStatus("OPEN");
        claim.setReceivedAt(Instant.now());
        claim.setCreatedBy(currentUser);

        claim = claimRepository.save(claim);
        log.info("Warranty claim created: {} [{}] for warranty {}", claim.getClaimNumber(), claim.getId(), warrantyId);
        return toClaimResponse(claim);
    }

    @PreAuthorize("hasAuthority('WARRANTY_VIEW')")
    @Transactional(readOnly = true)
    public Page<WarrantyClaimResponse> searchClaims(UUID storeId, String status, Pageable pageable) {
        return claimRepository.searchClaims(storeId, status, pageable).map(this::toClaimResponse);
    }

    @PreAuthorize("hasAuthority('WARRANTY_VIEW')")
    @Transactional(readOnly = true)
    public WarrantyClaimResponse getClaim(UUID claimId) {
        WarrantyClaim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("WarrantyClaim", claimId));
        return toClaimResponse(claim);
    }

    @PreAuthorize("hasAuthority('WARRANTY_MANAGE')")
    @Transactional
    public WarrantyClaimResponse updateClaimStatus(UUID claimId, UpdateWarrantyClaimStatusRequest req, User currentUser) {
        WarrantyClaim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("WarrantyClaim", claimId));

        claim.setStatus(req.getStatus());
        if (req.getActionTaken() != null) {
            claim.setActionTaken(req.getActionTaken());
        }
        if (req.getRepairCost() != null) {
            claim.setRepairCost(req.getRepairCost());
        }
        if (req.getRepairCenter() != null) {
            claim.setRepairCenter(req.getRepairCenter());
        }

        if ("DELIVERED".equals(req.getStatus())) {
            claim.setDeliveredAt(Instant.now());
        } else if ("RECEIVED".equals(req.getStatus()) && claim.getReceivedAt() == null) {
            claim.setReceivedAt(Instant.now());
        }

        claim = claimRepository.save(claim);
        log.info("Warranty claim {} updated to status {} by {}", claim.getClaimNumber(), req.getStatus(), currentUser.getUsername());
        return toClaimResponse(claim);
    }

    public WarrantyResponse toResponse(Warranty w) {
        List<WarrantyClaimResponse> claimResponses = w.getClaims().stream()
                .map(this::toClaimResponse)
                .collect(Collectors.toList());

        return WarrantyResponse.builder()
                .id(w.getId())
                .productId(w.getProductId())
                .productName(w.getProductName())
                .productSku(w.getProductSku())
                .serialNumberId(w.getSerialNumberId())
                .serialNumberValue(w.getSerialNumberValue())
                .customerId(w.getCustomerId())
                .customerName(w.getCustomerName())
                .customerPhone(w.getCustomerPhone())
                .saleId(w.getSaleId())
                .saleInvoiceNumber(w.getSaleInvoiceNumber())
                .startDate(w.getStartDate())
                .endDate(w.getEndDate())
                .durationMonths(w.getDurationMonths())
                .terms(w.getTerms())
                .status(w.getStatus())
                .createdAt(w.getCreatedAt())
                .claims(claimResponses)
                .build();
    }

    public WarrantyClaimResponse toClaimResponse(WarrantyClaim c) {
        return WarrantyClaimResponse.builder()
                .id(c.getId())
                .warrantyId(c.getWarrantyId())
                .customerId(c.getCustomerId())
                .customerName(c.getCustomerName())
                .claimNumber(c.getClaimNumber())
                .claimDate(c.getClaimDate())
                .problemDescription(c.getProblemDescription())
                .deviceCondition(c.getDeviceCondition())
                .actionTaken(c.getActionTaken())
                .supplierId(c.getSupplierId())
                .supplierName(c.getSupplierName())
                .repairCenter(c.getRepairCenter())
                .repairCost(c.getRepairCost())
                .status(c.getStatus())
                .receivedAt(c.getReceivedAt())
                .deliveredAt(c.getDeliveredAt())
                .createdByUsername(c.getCreatedByUsername())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
