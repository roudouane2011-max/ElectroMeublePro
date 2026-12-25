package com.electrofurniture.retail.purchases.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.inventory.entity.Warehouse;
import com.electrofurniture.retail.inventory.repository.WarehouseRepository;
import com.electrofurniture.retail.inventory.service.InventoryService;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.purchases.dto.PurchaseDtos.*;
import com.electrofurniture.retail.purchases.entity.Purchase;
import com.electrofurniture.retail.purchases.entity.PurchaseItem;
import com.electrofurniture.retail.purchases.entity.PurchasePayment;
import com.electrofurniture.retail.purchases.repository.PurchaseItemRepository;
import com.electrofurniture.retail.purchases.repository.PurchasePaymentRepository;
import com.electrofurniture.retail.purchases.repository.PurchaseRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.suppliers.entity.Supplier;
import com.electrofurniture.retail.suppliers.repository.SupplierRepository;
import com.electrofurniture.retail.suppliers.service.SupplierService;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final PurchaseItemRepository purchaseItemRepository;
    private final PurchasePaymentRepository purchasePaymentRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierService supplierService;
    private final ProductRepository productRepository;
    private final ProductSerialNumberRepository productSerialNumberRepository;
    private final WarehouseRepository warehouseRepository;
    private final StoreRepository storeRepository;
    private final InventoryService inventoryService;
    private final com.electrofurniture.retail.accounting.service.CentralizedPostingEngine postingEngine;

    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    @Transactional(readOnly = true)
    public Page<PurchaseResponse> searchPurchases(
            UUID storeId, UUID supplierId, String status,
            LocalDate startDate, LocalDate endDate, Pageable pageable) {

        return purchaseRepository.searchPurchases(storeId, supplierId, status, startDate, endDate, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    @Transactional(readOnly = true)
    public PurchaseResponse getPurchase(UUID storeId, UUID purchaseId) {
        Purchase purchase = purchaseRepository.findActiveByIdAndStoreId(purchaseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", purchaseId));
        return toResponse(purchase);
    }

    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    @Transactional
    public PurchaseResponse createPurchase(UUID storeId, CreatePurchaseRequest req, User currentUser) {
        // Idempotency check
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            Optional<Purchase> existing = purchaseRepository.findByIdempotencyKey(req.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Returning existing purchase for idempotencyKey: {}", req.getIdempotencyKey());
                return toResponse(existing.orElseThrow());
            }
        }

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Supplier supplier = supplierRepository.findByIdAndStoreId(req.getSupplierId(), storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", req.getSupplierId()));

        // Check unique invoice number for supplier
        if (purchaseRepository.findBySupplierIdAndInvoiceNumber(supplier.getId(), req.getInvoiceNumber()).isPresent()) {
            throw new BusinessException("DUPLICATE_INVOICE", "Invoice number '" + req.getInvoiceNumber() + "' already exists for this supplier");
        }

        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("EMPTY_PURCHASE", "Purchase must contain at least one item");
        }

        Purchase purchase = new Purchase();
        purchase.setStore(store);
        purchase.setSupplier(supplier);
        purchase.setInvoiceNumber(req.getInvoiceNumber());
        purchase.setStatus("DRAFT");
        purchase.setInvoiceDate(req.getInvoiceDate() != null ? req.getInvoiceDate() : LocalDate.now());
        purchase.setReceivedDate(req.getReceivedDate());
        purchase.setDueDate(req.getDueDate());
        purchase.setPaymentTerms(req.getPaymentTerms());
        purchase.setControlTotalNote(req.getControlTotalNote());
        purchase.setFileUrl(req.getFileUrl());
        purchase.setIdempotencyKey(req.getIdempotencyKey());
        purchase.setCreatedBy(currentUser);

        BigDecimal extraCosts = req.getExtraCosts() != null ? req.getExtraCosts() : BigDecimal.ZERO;
        purchase.setExtraCosts(extraCosts);

        // Pre-validate products & warehouses and compute preliminary item totals
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        List<ItemCalculationHelper> helpers = new ArrayList<>();

        for (PurchaseItemRequest itemReq : req.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", itemReq.getProductId()));
            if (!product.getStore().getId().equals(storeId)) {
                throw new BusinessException("INVALID_PRODUCT", "Product does not belong to this store");
            }

            Warehouse warehouse = warehouseRepository.findById(itemReq.getWarehouseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Warehouse", itemReq.getWarehouseId()));
            if (!warehouse.getStore().getId().equals(storeId)) {
                throw new BusinessException("INVALID_WAREHOUSE", "Warehouse does not belong to this store");
            }

            BigDecimal unitPrice = itemReq.getUnitPrice();
            int qty = itemReq.getQuantity();
            BigDecimal discount = itemReq.getDiscountAmount() != null ? itemReq.getDiscountAmount() : BigDecimal.ZERO;
            BigDecimal tax = itemReq.getTaxAmount() != null ? itemReq.getTaxAmount() : BigDecimal.ZERO;

            BigDecimal lineGross = unitPrice.multiply(BigDecimal.valueOf(qty));
            BigDecimal lineNet = lineGross.subtract(discount);
            if (lineNet.compareTo(BigDecimal.ZERO) < 0) {
                lineNet = BigDecimal.ZERO;
            }
            BigDecimal lineTotal = lineNet.add(tax);

            subtotal = subtotal.add(lineNet);
            taxTotal = taxTotal.add(tax);

            helpers.add(new ItemCalculationHelper(product, warehouse, itemReq, lineNet, lineTotal));
        }

        purchase.setSubtotal(subtotal);
        purchase.setTaxTotal(taxTotal);
        BigDecimal grandTotal = subtotal.add(taxTotal).add(extraCosts);
        purchase.setGrandTotal(grandTotal);
        purchase.setAmountPaid(BigDecimal.ZERO);
        purchase.setAmountRemaining(grandTotal);

        Purchase savedPurchase = purchaseRepository.save(purchase);

        // Build purchase items with landed cost share
        List<PurchaseItem> items = new ArrayList<>();
        Map<PurchaseItem, List<String>> itemSerialsMap = new LinkedHashMap<>();

        for (ItemCalculationHelper helper : helpers) {
            PurchaseItem item = new PurchaseItem();
            item.setPurchase(savedPurchase);
            item.setProduct(helper.product);
            item.setWarehouse(helper.warehouse);
            item.setLocationId(helper.req.getLocationId());
            item.setQuantity(helper.req.getQuantity());
            item.setUnitPrice(helper.req.getUnitPrice());
            item.setDiscountAmount(helper.req.getDiscountAmount() != null ? helper.req.getDiscountAmount() : BigDecimal.ZERO);
            item.setTaxAmount(helper.req.getTaxAmount() != null ? helper.req.getTaxAmount() : BigDecimal.ZERO);
            item.setLineTotal(helper.lineTotal);

            // Landed cost share proportion based on lineNet / subtotal
            BigDecimal landedCostShare = BigDecimal.ZERO;
            if (extraCosts.compareTo(BigDecimal.ZERO) > 0 && subtotal.compareTo(BigDecimal.ZERO) > 0) {
                landedCostShare = extraCosts.multiply(helper.lineNet)
                        .divide(subtotal, 4, RoundingMode.HALF_UP);
            }
            item.setLandedCostShare(landedCostShare);

            // Unit cost snapshot including landed cost share
            BigDecimal totalItemCost = helper.lineTotal.add(landedCostShare);
            BigDecimal unitCostSnapshot = totalItemCost.divide(BigDecimal.valueOf(item.getQuantity()), 4, RoundingMode.HALF_UP);
            item.setPurchaseCostSnapshot(unitCostSnapshot);

            PurchaseItem savedItem = purchaseItemRepository.save(item);
            items.add(savedItem);

            if (helper.req.getSerialNumbers() != null && !helper.req.getSerialNumbers().isEmpty()) {
                itemSerialsMap.put(savedItem, helper.req.getSerialNumbers());
            }
        }
        savedPurchase.setItems(items);

        log.info("Purchase draft created: {} [Invoice: {}] by {}", savedPurchase.getId(), savedPurchase.getInvoiceNumber(), currentUser.getUsername());

        // If requested to confirm immediately upon receipt
        if (Boolean.TRUE.equals(req.getConfirmImmediately())) {
            confirmPurchaseInternal(savedPurchase, itemSerialsMap, currentUser);
        }

        return toResponse(savedPurchase);
    }

    @PreAuthorize("hasAuthority('PURCHASE_CONFIRM')")
    @Transactional
    public PurchaseResponse confirmPurchase(UUID storeId, UUID purchaseId, ConfirmPurchaseRequest req, User currentUser) {
        Purchase purchase = purchaseRepository.findActiveByIdAndStoreId(purchaseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", purchaseId));

        if (!"DRAFT".equals(purchase.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "Only DRAFT purchases can be confirmed. Current status: " + purchase.getStatus());
        }

        Map<PurchaseItem, List<String>> itemSerialsMap = new LinkedHashMap<>();
        if (req != null && req.getItemSerialNumbers() != null) {
            for (PurchaseItem item : purchase.getItems()) {
                if (req.getItemSerialNumbers().containsKey(item.getId())) {
                    itemSerialsMap.put(item, req.getItemSerialNumbers().get(item.getId()));
                }
            }
        }

        confirmPurchaseInternal(purchase, itemSerialsMap, currentUser);
        return toResponse(purchase);
    }

    private void confirmPurchaseInternal(Purchase purchase, Map<PurchaseItem, List<String>> itemSerialsMap, User currentUser) {
        UUID storeId = purchase.getStore().getId();

        for (PurchaseItem item : purchase.getItems()) {
            Product product = item.getProduct();
            Warehouse warehouse = item.getWarehouse();

            // 1. Record stock movement
            inventoryService.recordMovement(
                    storeId,
                    product.getId(),
                    warehouse.getId(),
                    "PURCHASE",
                    item.getQuantity(),
                    item.getPurchaseCostSnapshot(),
                    "PURCHASE",
                    purchase.getId(),
                    "Purchase Invoice: " + purchase.getInvoiceNumber(),
                    currentUser
            );

            // 2. Update product purchase price snapshot to the latest purchase cost
            product.setPurchasePrice(item.getPurchaseCostSnapshot());
            productRepository.save(product);

            // 3. Register serial numbers if provided
            List<String> serials = itemSerialsMap != null ? itemSerialsMap.get(item) : null;
            if (serials != null && !serials.isEmpty()) {
                if (serials.size() != item.getQuantity()) {
                    throw new BusinessException("SERIAL_COUNT_MISMATCH",
                            "Number of serial numbers (" + serials.size() + ") does not match item quantity (" + item.getQuantity() + ") for product: " + product.getSku());
                }

                for (String sn : serials) {
                    if (sn == null || sn.isBlank()) {
                        throw new BusinessException("INVALID_SERIAL", "Serial number cannot be blank");
                    }
                    if (productSerialNumberRepository.existsBySerialNumber(sn.trim())) {
                        throw new BusinessException("DUPLICATE_SERIAL", "Serial number '" + sn + "' already registered in system");
                    }

                    ProductSerialNumber psn = new ProductSerialNumber();
                    psn.setProduct(product);
                    psn.setSerialNumber(sn.trim());
                    psn.setSerialStatus("IN_STOCK");
                    psn.setPurchaseItemId(item.getId());
                    productSerialNumberRepository.save(psn);
                }
            } else if (product.isHasSerialNumber()) {
                log.warn("Product {} requires serial numbers, but none were registered during purchase confirmation.", product.getSku());
            }
        }

        // 4. Update supplier payable balance & record transaction
        supplierService.updateBalanceAndRecordTransaction(
                purchase.getSupplier().getId(),
                "INVOICE",
                purchase.getGrandTotal(),
                purchase.getInvoiceNumber(),
                purchase.getId(),
                "Confirmed purchase invoice: " + purchase.getInvoiceNumber(),
                currentUser
        );

        // 5. Update purchase status
        purchase.setStatus("CONFIRMED");
        purchase.setConfirmedAt(Instant.now());
        purchase.setConfirmedBy(currentUser);
        purchaseRepository.save(purchase);

        // 6. SCF Accounting Double-Entry Automatic Posting
        try {
            postingEngine.postPurchase(
                    purchase.getId(),
                    purchase.getInvoiceNumber(),
                    purchase.getInvoiceDate() != null ? purchase.getInvoiceDate() : LocalDate.now(),
                    storeId,
                    purchase.getSupplier().getId(),
                    purchase.getSupplier().getName(),
                    purchase.getGrandTotal(),
                    currentUser != null ? currentUser.getId() : null
            );
        } catch (Exception ex) {
            log.warn("Could not post purchase {} to SCF accounting: {}", purchase.getInvoiceNumber(), ex.getMessage());
        }

        log.info("Purchase confirmed: {} [Grand Total: {} DZD] by {}", purchase.getId(), purchase.getGrandTotal(), currentUser.getUsername());
    }

    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    @Transactional
    public PurchaseResponse addPayment(UUID storeId, UUID purchaseId, PurchasePaymentRequest req, User currentUser) {
        Purchase purchase = purchaseRepository.findActiveByIdAndStoreId(purchaseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", purchaseId));

        if ("DRAFT".equals(purchase.getStatus()) || "VOID".equals(purchase.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "Payments cannot be added to a " + purchase.getStatus() + " purchase");
        }

        if (req.getAmount().compareTo(purchase.getAmountRemaining()) > 0) {
            throw new BusinessException("PAYMENT_EXCEEDS_REMAINING",
                    "Payment amount (" + req.getAmount() + ") exceeds remaining balance (" + purchase.getAmountRemaining() + ")");
        }

        PurchasePayment payment = new PurchasePayment();
        payment.setPurchase(purchase);
        payment.setPaymentMethod(req.getPaymentMethod());
        payment.setAmount(req.getAmount());
        payment.setReference(req.getReference());
        payment.setPaymentDate(req.getPaymentDate() != null ? req.getPaymentDate() : LocalDate.now());
        payment.setNotes(req.getNotes());
        payment.setCreatedBy(currentUser);

        purchasePaymentRepository.save(payment);
        purchase.getPayments().add(payment);

        // Update purchase amounts
        BigDecimal newAmountPaid = purchase.getAmountPaid().add(req.getAmount());
        BigDecimal newRemaining = purchase.getAmountRemaining().subtract(req.getAmount());

        purchase.setAmountPaid(newAmountPaid);
        purchase.setAmountRemaining(newRemaining);

        if (newRemaining.compareTo(BigDecimal.ZERO) <= 0) {
            purchase.setStatus("PAID");
        } else {
            purchase.setStatus("PARTIALLY_PAID");
        }

        purchaseRepository.save(purchase);

        // Record supplier payment transaction (reduces payable owed to supplier)
        supplierService.updateBalanceAndRecordTransaction(
                purchase.getSupplier().getId(),
                "PAYMENT",
                req.getAmount().negate(),
                req.getReference() != null ? req.getReference() : purchase.getInvoiceNumber(),
                purchase.getId(),
                "Payment of " + req.getAmount() + " DZD for invoice " + purchase.getInvoiceNumber(),
                currentUser
        );

        log.info("Payment of {} added to purchase {} by {}", req.getAmount(), purchase.getId(), currentUser.getUsername());
        return toResponse(purchase);
    }

    @PreAuthorize("hasAuthority('PURCHASE_CANCEL')")
    @Transactional
    public PurchaseResponse voidPurchase(UUID storeId, UUID purchaseId, VoidPurchaseRequest req, User currentUser) {
        Purchase purchase = purchaseRepository.findActiveByIdAndStoreId(purchaseId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", purchaseId));

        if ("VOID".equals(purchase.getStatus())) {
            throw new BusinessException("ALREADY_VOID", "Purchase is already voided");
        }

        if (purchase.getAmountPaid().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("CANNOT_VOID_PAID", "Cannot void purchase with payments applied. Reverse payments first.");
        }

        if ("CONFIRMED".equals(purchase.getStatus()) || "PARTIALLY_PAID".equals(purchase.getStatus())) {
            // Reverse stock movement
            for (PurchaseItem item : purchase.getItems()) {
                inventoryService.recordMovement(
                        storeId,
                        item.getProduct().getId(),
                        item.getWarehouse().getId(),
                        "RETURN_OUT",
                        -item.getQuantity(),
                        item.getPurchaseCostSnapshot(),
                        "PURCHASE",
                        purchase.getId(),
                        "Void purchase invoice: " + purchase.getInvoiceNumber() + ". Reason: " + req.getReason(),
                        currentUser
                );

                // Unregister serial numbers if any were registered
                List<ProductSerialNumber> serials = productSerialNumberRepository.findByPurchaseItemId(item.getId());
                for (ProductSerialNumber psn : serials) {
                    if ("SOLD".equals(psn.getSerialStatus())) {
                        throw new BusinessException("SERIAL_ALREADY_SOLD",
                                "Cannot void purchase because serial number '" + psn.getSerialNumber() + "' has already been sold to a customer");
                    }
                    productSerialNumberRepository.delete(psn);
                }
            }

            // Reverse supplier balance
            supplierService.updateBalanceAndRecordTransaction(
                    purchase.getSupplier().getId(),
                    "ADJUSTMENT",
                    purchase.getGrandTotal().negate(),
                    purchase.getInvoiceNumber(),
                    purchase.getId(),
                    "Void invoice " + purchase.getInvoiceNumber() + ": " + req.getReason(),
                    currentUser
            );
        }

        purchase.setStatus("VOID");
        purchase.setDeletedAt(Instant.now());
        purchase.setDeletedBy(currentUser);
        purchase.setVoidReason(req.getReason());
        purchaseRepository.save(purchase);

        log.info("Purchase {} voided by {}. Reason: {}", purchase.getId(), currentUser.getUsername(), req.getReason());
        return toResponse(purchase);
    }

    public PurchaseResponse toResponse(Purchase p) {
        List<PurchaseItem> itemsList = p.getItems() != null ? p.getItems() : java.util.Collections.emptyList();
        List<PurchaseItemResponse> itemResponses = itemsList.stream().map(item -> {
            List<String> serials = productSerialNumberRepository.findByPurchaseItemId(item.getId())
                    .stream()
                    .map(ProductSerialNumber::getSerialNumber)
                    .collect(Collectors.toList());

            return PurchaseItemResponse.builder()
                    .id(item.getId())
                    .productId(item.getProductId())
                    .productName(item.getProductName())
                    .productSku(item.getProductSku())
                    .warehouseId(item.getWarehouseId())
                    .warehouseName(item.getWarehouseName())
                    .locationId(item.getLocationId())
                    .quantity(item.getQuantity())
                    .unitPrice(item.getUnitPrice())
                    .discountAmount(item.getDiscountAmount())
                    .taxAmount(item.getTaxAmount())
                    .lineTotal(item.getLineTotal())
                    .landedCostShare(item.getLandedCostShare())
                    .purchaseCostSnapshot(item.getPurchaseCostSnapshot())
                    .serialNumbers(serials)
                    .build();
        }).collect(Collectors.toList());

        List<PurchasePayment> paymentsList = p.getPayments() != null ? p.getPayments() : java.util.Collections.emptyList();
        List<PurchasePaymentResponse> paymentResponses = paymentsList.stream().map(pmt ->
                PurchasePaymentResponse.builder()
                        .id(pmt.getId())
                        .purchaseId(pmt.getPurchaseId())
                        .paymentMethod(pmt.getPaymentMethod())
                        .amount(pmt.getAmount())
                        .reference(pmt.getReference())
                        .paymentDate(pmt.getPaymentDate())
                        .notes(pmt.getNotes())
                        .createdByUsername(pmt.getCreatedByUsername())
                        .createdAt(pmt.getCreatedAt())
                        .build()
        ).collect(Collectors.toList());

        return PurchaseResponse.builder()
                .id(p.getId())
                .storeId(p.getStoreId())
                .supplierId(p.getSupplierId())
                .supplierName(p.getSupplierName())
                .invoiceNumber(p.getInvoiceNumber())
                .status(p.getStatus())
                .invoiceDate(p.getInvoiceDate())
                .receivedDate(p.getReceivedDate())
                .dueDate(p.getDueDate())
                .paymentTerms(p.getPaymentTerms())
                .subtotal(p.getSubtotal())
                .taxTotal(p.getTaxTotal())
                .extraCosts(p.getExtraCosts())
                .grandTotal(p.getGrandTotal())
                .amountPaid(p.getAmountPaid())
                .amountRemaining(p.getAmountRemaining())
                .controlTotalNote(p.getControlTotalNote())
                .fileUrl(p.getFileUrl())
                .idempotencyKey(p.getIdempotencyKey())
                .createdByUsername(p.getCreatedByUsername())
                .createdAt(p.getCreatedAt())
                .confirmedAt(p.getConfirmedAt())
                .voidReason(p.getVoidReason())
                .items(itemResponses)
                .payments(paymentResponses)
                .build();
    }

    private static class ItemCalculationHelper {
        final Product product;
        final Warehouse warehouse;
        final PurchaseItemRequest req;
        final BigDecimal lineNet;
        final BigDecimal lineTotal;

        ItemCalculationHelper(Product product, Warehouse warehouse, PurchaseItemRequest req, BigDecimal lineNet, BigDecimal lineTotal) {
            this.product = product;
            this.warehouse = warehouse;
            this.req = req;
            this.lineNet = lineNet;
            this.lineTotal = lineTotal;
        }
    }
}
