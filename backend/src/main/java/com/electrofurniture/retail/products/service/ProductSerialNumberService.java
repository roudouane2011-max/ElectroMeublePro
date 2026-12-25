package com.electrofurniture.retail.products.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.ConflictException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.products.dto.SerialDtos.*;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductSerialNumberService {

    private final ProductSerialNumberRepository serialRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    @Transactional
    @PreAuthorize("hasAuthority('PRODUCT_UPDATE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public List<SerialResponse> registerSerials(UUID storeId, UUID productId, List<String> serialNumbers, User currentUser) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        if (!product.getStore().getId().equals(storeId)) {
            throw new ResourceNotFoundException("Product", productId);
        }

        List<SerialResponse> created = new ArrayList<>();
        for (String sn : serialNumbers) {
            String cleanSn = sn.trim();
            if (cleanSn.isBlank()) continue;

            if (serialRepository.existsBySerialNumber(cleanSn)) {
                throw new ConflictException("Serial number already registered: " + cleanSn);
            }

            ProductSerialNumber serial = new ProductSerialNumber();
            serial.setProduct(product);
            serial.setSerialNumber(cleanSn);
            serial.setSerialStatus("IN_STOCK");
            ProductSerialNumber saved = serialRepository.save(serial);

            created.add(toResponse(saved));
        }

        if (!product.isHasSerialNumber()) {
            product.setHasSerialNumber(true);
            productRepository.save(product);
        }

        auditService.log(storeId, currentUser, "SERIALS_REGISTERED", "PRODUCT", productId,
                null, "Registered " + created.size() + " serial numbers for " + product.getSku());

        return created;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    public List<SerialResponse> getProductSerials(UUID storeId, UUID productId, String status) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        if (!product.getStore().getId().equals(storeId)) {
            throw new ResourceNotFoundException("Product", productId);
        }

        List<ProductSerialNumber> serials;
        if (status != null && !status.isBlank()) {
            serials = serialRepository.findByProductIdAndSerialStatus(productId, status.trim().toUpperCase());
        } else {
            serials = serialRepository.findByProductId(productId);
        }

        return serials.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PRODUCT_VIEW') or hasAuthority('SALE_CREATE')")
    public SerialLookupResponse lookupSerial(UUID storeId, String serialNumber) {
        ProductSerialNumber sn = serialRepository.findBySerialNumberAndStoreId(serialNumber.trim(), storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Serial number not found: " + serialNumber));

        return SerialLookupResponse.builder()
                .id(sn.getId())
                .productId(sn.getProduct().getId())
                .productSku(sn.getProduct().getSku())
                .productNameAr(sn.getProduct().getNameAr())
                .serialNumber(sn.getSerialNumber())
                .serialStatus(sn.getSerialStatus())
                .warrantyMonths(sn.getProduct().getWarrantyMonths())
                .soldAt(sn.getSoldAt())
                .createdAt(sn.getCreatedAt())
                .build();
    }

    private SerialResponse toResponse(ProductSerialNumber sn) {
        return SerialResponse.builder()
                .id(sn.getId())
                .productId(sn.getProduct().getId())
                .serialNumber(sn.getSerialNumber())
                .serialStatus(sn.getSerialStatus())
                .soldAt(sn.getSoldAt())
                .createdAt(sn.getCreatedAt())
                .build();
    }
}
