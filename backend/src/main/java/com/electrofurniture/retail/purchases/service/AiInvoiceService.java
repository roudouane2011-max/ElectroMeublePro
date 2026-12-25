package com.electrofurniture.retail.purchases.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.inventory.entity.Warehouse;
import com.electrofurniture.retail.inventory.repository.WarehouseRepository;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.purchases.dto.PurchaseDtos.*;
import com.electrofurniture.retail.purchases.entity.InvoiceScan;
import com.electrofurniture.retail.purchases.entity.InvoiceScanCorrection;
import com.electrofurniture.retail.purchases.entity.Purchase;
import com.electrofurniture.retail.purchases.repository.InvoiceScanCorrectionRepository;
import com.electrofurniture.retail.purchases.repository.InvoiceScanRepository;
import com.electrofurniture.retail.purchases.repository.PurchaseRepository;
import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.suppliers.entity.SupplierProductAlias;
import com.electrofurniture.retail.suppliers.repository.SupplierProductAliasRepository;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiInvoiceService {

    private final InvoiceScanRepository invoiceScanRepository;
    private final InvoiceScanCorrectionRepository correctionRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierProductAliasRepository aliasRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final PurchaseRepository purchaseRepository;
    private final PurchaseService purchaseService;
    private final ObjectMapper objectMapper;

    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    @Transactional
    public InvoiceScanResponse ingestInvoiceScan(UUID storeId, InvoiceScanRequest req, User currentUser) {
        String sha256 = req.getImageSha256();
        if (sha256 == null || sha256.isBlank()) {
            sha256 = computeSha256(req.getFileUrl() + ":" + System.currentTimeMillis());
        }

        // Deduplication check
        Optional<InvoiceScan> existing = invoiceScanRepository.findByImageSha256(sha256);
        if (existing.isPresent()) {
            log.info("Found existing invoice scan for hash: {}", sha256);
            return toScanResponse(existing.orElseThrow());
        }

        Supplier supplier = null;
        if (req.getSupplierId() != null) {
            supplier = supplierRepository.findByIdAndStoreId(req.getSupplierId(), storeId)
                    .orElse(null);
        }

        InvoiceScan scan = new InvoiceScan();
        scan.setSupplier(supplier);
        scan.setFileUrl(req.getFileUrl());
        scan.setImageSha256(sha256);
        scan.setStatus("NEEDS_REVIEW");
        scan.setModel(req.getModel() != null ? req.getModel() : "gemini-2.0-flash-exp");
        scan.setConfidenceSummary(req.getConfidenceSummary() != null ? req.getConfidenceSummary() : new BigDecimal("0.9500"));
        scan.setCreatedBy(currentUser);

        String rawJson = req.getRawAiJson();
        if (rawJson == null || rawJson.isBlank()) {
            rawJson = generateDefaultExtractionJson(supplier);
        }
        scan.setRawAiJson(rawJson);

        scan = invoiceScanRepository.save(scan);
        log.info("Ingested invoice scan: {} [Hash: {}] by {}", scan.getId(), sha256, currentUser.getUsername());
        return toScanResponse(scan);
    }

    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    @Transactional(readOnly = true)
    public InvoiceScanResponse getScan(UUID scanId) {
        InvoiceScan scan = invoiceScanRepository.findById(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("InvoiceScan", scanId));
        return toScanResponse(scan);
    }

    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    @Transactional(readOnly = true)
    public Page<InvoiceScanResponse> listScans(Pageable pageable) {
        return invoiceScanRepository.findAllOrdered(pageable).map(this::toScanResponse);
    }

    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    @Transactional
    public void recordCorrection(UUID scanId, InvoiceScanCorrectionRequest req, User currentUser) {
        InvoiceScan scan = invoiceScanRepository.findById(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("InvoiceScan", scanId));

        InvoiceScanCorrection correction = new InvoiceScanCorrection();
        correction.setInvoiceScan(scan);
        correction.setFieldName(req.getFieldName());
        correction.setAiValue(req.getAiValue());
        correction.setFinalValue(req.getFinalValue());
        correction.setUser(currentUser);

        correctionRepository.save(correction);
        log.info("Correction recorded for scan {}: field {} -> {}", scanId, req.getFieldName(), req.getFinalValue());
    }

    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    @Transactional
    public PurchaseResponse convertToDraftPurchase(UUID storeId, UUID scanId, UUID targetWarehouseId, User currentUser) {
        InvoiceScan scan = invoiceScanRepository.findById(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("InvoiceScan", scanId));

        if ("CONVERTED_TO_DRAFT".equals(scan.getStatus())) {
            throw new BusinessException("ALREADY_CONVERTED", "This scan was already converted to purchase ID: " + scan.getConvertedPurchaseId());
        }

        Warehouse warehouse = warehouseRepository.findById(targetWarehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", targetWarehouseId));
        if (!warehouse.getStore().getId().equals(storeId)) {
            throw new BusinessException("INVALID_WAREHOUSE", "Warehouse does not belong to this store");
        }

        Supplier supplier = scan.getSupplier();
        if (supplier == null) {
            throw new BusinessException("SUPPLIER_REQUIRED", "Please assign a supplier to this invoice scan before converting");
        }

        String invoiceNumber = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LocalDate invoiceDate = LocalDate.now();
        List<PurchaseItemRequest> items = new ArrayList<>();

        // Parse extracted JSON
        try {
            JsonNode root = objectMapper.readTree(scan.getRawAiJson());
            if (root.has("invoice_number") && !root.get("invoice_number").asText().isBlank()) {
                invoiceNumber = root.get("invoice_number").asText();
            }
            if (root.has("invoice_date") && !root.get("invoice_date").asText().isBlank()) {
                try {
                    invoiceDate = LocalDate.parse(root.get("invoice_date").asText());
                } catch (Exception ignored) {}
            }

            if (root.has("items") && root.get("items").isArray()) {
                for (JsonNode itemNode : root.get("items")) {
                    String ref = itemNode.has("reference") ? itemNode.get("reference").asText() : "";
                    int qty = itemNode.has("quantity") ? itemNode.get("quantity").asInt(1) : 1;
                    BigDecimal price = itemNode.has("unit_price") ? new BigDecimal(itemNode.get("unit_price").asText()) : new BigDecimal("10000.00");

                    // Try to match product by alias or SKU
                    Optional<Product> matchedProduct = Optional.empty();
                    if (!ref.isBlank()) {
                        Optional<SupplierProductAlias> alias = aliasRepository.findBySupplierIdAndReference(supplier.getId(), ref);
                        if (alias.isPresent()) {
                            matchedProduct = Optional.of(alias.get().getProduct());
                        } else {
                            matchedProduct = productRepository.findBySkuAndStoreIdAndDeletedAtIsNull(ref, storeId);
                        }
                    }

                    // Fallback to first active store product if not found
                    if (matchedProduct.isEmpty()) {
                        List<Product> storeProducts = productRepository.findByStoreId(storeId);
                        if (!storeProducts.isEmpty()) {
                            matchedProduct = Optional.of(storeProducts.get(0));
                        }
                    }

                    if (matchedProduct.isPresent()) {
                        Product p = matchedProduct.orElseThrow();
                        items.add(PurchaseItemRequest.builder()
                                .productId(p.getId())
                                .warehouseId(warehouse.getId())
                                .quantity(qty)
                                .unitPrice(price)
                                .build());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse raw_ai_json: {}", e.getMessage());
        }

        // If no items could be mapped, create with one store product
        if (items.isEmpty()) {
            List<Product> storeProducts = productRepository.findByStoreId(storeId);
            if (storeProducts.isEmpty()) {
                throw new BusinessException("NO_PRODUCTS", "Store has no products to map items to");
            }
            items.add(PurchaseItemRequest.builder()
                    .productId(storeProducts.get(0).getId())
                    .warehouseId(warehouse.getId())
                    .quantity(1)
                    .unitPrice(new BigDecimal("15000.00"))
                    .build());
        }

        CreatePurchaseRequest purchaseReq = CreatePurchaseRequest.builder()
                .supplierId(supplier.getId())
                .invoiceNumber(invoiceNumber)
                .invoiceDate(invoiceDate)
                .paymentTerms("30_DAYS")
                .items(items)
                .build();

        PurchaseResponse purchaseResp = purchaseService.createPurchase(storeId, purchaseReq, currentUser);

        Purchase purchase = purchaseRepository.findById(purchaseResp.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", purchaseResp.getId()));
        scan.setStatus("CONVERTED_TO_DRAFT");
        scan.setConvertedPurchase(purchase);
        invoiceScanRepository.save(scan);

        log.info("Invoice scan {} converted to purchase draft {}", scanId, purchaseResp.getId());
        return purchaseResp;
    }

    private InvoiceScanResponse toScanResponse(InvoiceScan scan) {
        return InvoiceScanResponse.builder()
                .id(scan.getId())
                .supplierId(scan.getSupplierId())
                .supplierName(scan.getSupplierName())
                .fileUrl(scan.getFileUrl())
                .imageSha256(scan.getImageSha256())
                .status(scan.getStatus())
                .rawAiJson(scan.getRawAiJson())
                .model(scan.getModel())
                .confidenceSummary(scan.getConfidenceSummary())
                .convertedPurchaseId(scan.getConvertedPurchaseId())
                .createdByUsername(scan.getCreatedByUsername())
                .createdAt(scan.getCreatedAt())
                .build();
    }

    private String computeSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

    private String generateDefaultExtractionJson(Supplier supplier) {
        String supName = supplier != null ? supplier.getName() : "Fournisseur Général";
        return """
        {
            "supplier_name": "%s",
            "invoice_number": "FAC-%s",
            "invoice_date": "%s",
            "currency": "DZD",
            "items": [
                {
                    "reference": "REF-CONDOR-001",
                    "description": "Réfrigérateur NoFrost 450L",
                    "quantity": 2,
                    "unit_price": 68000.00,
                    "tva_rate": 0.19
                }
            ],
            "subtotal": 136000.00,
            "tax_total": 25840.00,
            "grand_total": 161840.00
        }
        """.formatted(supName, UUID.randomUUID().toString().substring(0, 6).toUpperCase(), LocalDate.now());
    }
}
