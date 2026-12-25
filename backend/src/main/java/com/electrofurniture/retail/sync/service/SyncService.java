package com.electrofurniture.retail.sync.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.devices.service.DeviceService;
import com.electrofurniture.retail.inventory.entity.StockBalance;
import com.electrofurniture.retail.inventory.repository.StockBalanceRepository;
import com.electrofurniture.retail.installments.entity.Installment;
import com.electrofurniture.retail.installments.entity.InstallmentPayment;
import com.electrofurniture.retail.installments.repository.InstallmentPaymentRepository;
import com.electrofurniture.retail.installments.repository.InstallmentRepository;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.sales.dto.SaleDtos.CreateSaleRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SaleItemRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SalePaymentRequest;
import com.electrofurniture.retail.sales.dto.SaleDtos.SaleResponse;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.sales.service.SaleService;
import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import com.electrofurniture.retail.settings.service.SettingsService;
import com.electrofurniture.retail.sync.dto.SyncDtos.*;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final ProductRepository productRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final InstallmentRepository installmentRepository;
    private final InstallmentPaymentRepository installmentPaymentRepository;
    private final SaleService saleService;
    private final SettingsService settingsService;
    private final DeviceService deviceService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public SyncPullResponse pullCatalog(UUID storeId, Instant since, UUID warehouseId) {
        Instant serverTime = Instant.now();
        SystemSettings settings = settingsService.getSettings(storeId);

        // Fetch products
        List<Product> products = productRepository.findByStoreId(storeId);
        boolean viewCost = canViewCost();
        List<SyncProductItem> productItems = products.stream()
                .filter(p -> since == null || p.getCreatedAt().isAfter(since))
                .map(p -> SyncProductItem.builder()
                        .id(p.getId())
                        .sku(p.getSku())
                        .barcode(p.getBarcode())
                        .nameAr(p.getNameAr())
                        .nameFr(p.getNameFr())
                        .category(p.getCategory() != null ? p.getCategory().getNameAr() : null)
                        .salePrice(p.getRetailPrice())
                        .costPrice(viewCost ? p.getPurchasePrice() : null)
                        .isAppliance(p.isHasSerialNumber() || "APPLIANCE".equalsIgnoreCase(p.getProductType()))
                        .active(p.isActive())
                        .build())
                .collect(Collectors.toList());

        // Fetch stock balances
        List<StockBalance> balances;
        if (warehouseId != null) {
            balances = stockBalanceRepository.findByStoreIdAndWarehouseId(storeId, warehouseId);
        } else {
            balances = stockBalanceRepository.findByStoreId(storeId);
        }
        List<SyncStockItem> stockItems = balances.stream()
                .map(sb -> SyncStockItem.builder()
                        .productId(sb.getProduct().getId())
                        .warehouseId(sb.getWarehouse().getId())
                        .quantity(BigDecimal.valueOf(sb.getQuantityAvailable()))
                        .reservedQuantity(BigDecimal.valueOf(sb.getQuantityPhysical() - sb.getQuantityAvailable()))
                        .build())
                .collect(Collectors.toList());

        // Fetch customers
        List<Customer> customers = customerRepository.findByStoreId(storeId);
        List<SyncCustomerItem> customerItems = customers.stream()
                .filter(c -> since == null || c.getCreatedAt().isAfter(since))
                .map(c -> SyncCustomerItem.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .phone(c.getPhone1())
                        .balance(c.getCreditBalance())
                        .creditLimit(c.getCreditLimit())
                        .build())
                .collect(Collectors.toList());

        return SyncPullResponse.builder()
                .serverTime(serverTime)
                .settings(settings)
                .products(productItems)
                .stocks(stockItems)
                .customers(customerItems)
                .build();
    }

    public SyncPushResponse pushOfflineSales(UUID storeId, SyncPushRequest request, User currentUser) {
        Instant serverTime = Instant.now();
        List<SyncItemResult> results = new ArrayList<>();
        int synced = 0;
        int failed = 0;

        if (request.getDeviceId() != null && !request.getDeviceId().isBlank()) {
            deviceService.recordHeartbeat(storeId, request.getDeviceId());
        }

        for (OfflineSale offlineSale : request.getSales()) {
            String clientRef = offlineSale.getClientReferenceId();
            try {
                // Check if already processed
                if (clientRef != null && !clientRef.isBlank()) {
                    Optional<Sale> existing = saleRepository.findByIdempotencyKey(clientRef);
                    if (existing.isPresent()) {
                        Sale ex = existing.orElseThrow();
                        results.add(SyncItemResult.builder()
                                .clientReferenceId(clientRef)
                                .saleId(ex.getId())
                                .invoiceNumber(ex.getInvoiceNumber())
                                .status("ALREADY_SYNCED")
                                .build());
                        continue;
                    }
                }

                // Convert to CreateSaleRequest
                CreateSaleRequest createReq = new CreateSaleRequest();
                createReq.setCustomerId(offlineSale.getCustomerId());
                createReq.setWarehouseId(offlineSale.getWarehouseId());
                createReq.setDeliveryFee(offlineSale.getDeliveryFee() != null ? offlineSale.getDeliveryFee() : BigDecimal.ZERO);
                createReq.setNotes(offlineSale.getNotes() != null ? offlineSale.getNotes() : "Offline Synced Sale");
                createReq.setIdempotencyKey(clientRef);

                List<SaleItemRequest> itemRequests = offlineSale.getItems().stream().map(it -> {
                    SaleItemRequest ir = new SaleItemRequest();
                    ir.setProductId(it.getProductId());
                    ir.setSerialNumber(it.getSerialNumber());
                    ir.setQuantity(it.getQuantity() > 0 ? it.getQuantity() : 1);
                    ir.setUnitPrice(it.getUnitPrice());
                    ir.setDiscountAmount(it.getDiscountAmount());
                    return ir;
                }).collect(Collectors.toList());
                createReq.setItems(itemRequests);

                if (offlineSale.getPayments() != null && !offlineSale.getPayments().isEmpty()) {
                    List<SalePaymentRequest> paymentRequests = offlineSale.getPayments().stream().map(p -> {
                        SalePaymentRequest pr = new SalePaymentRequest();
                        pr.setPaymentMethod(p.getPaymentMethod());
                        pr.setAmount(p.getAmount());
                        pr.setReference(p.getReference());
                        return pr;
                    }).collect(Collectors.toList());
                    createReq.setPayments(paymentRequests);
                }

                SaleResponse saleResponse = saleService.createSale(storeId, createReq, currentUser);

                results.add(SyncItemResult.builder()
                        .clientReferenceId(clientRef)
                        .saleId(saleResponse.getId())
                        .invoiceNumber(saleResponse.getInvoiceNumber())
                        .status("SUCCESS")
                        .build());
                synced++;
            } catch (Exception e) {
                log.error("Failed to sync offline sale {}: {}", clientRef, e.getMessage());
                results.add(SyncItemResult.builder()
                        .clientReferenceId(clientRef)
                        .status("FAILED")
                        .errorMessage(e.getMessage())
                        .build());
                failed++;
            }
        }

        auditService.log(storeId, currentUser, "OFFLINE_SYNC_PUSH", "SYNC", null,
                null, "Device=" + request.getDeviceId() + " Synced=" + synced + " Failed=" + failed);

        return SyncPushResponse.builder()
                .serverTime(serverTime)
                .syncedCount(synced)
                .failedCount(failed)
                .results(results)
                .build();
    }

    public SyncStatusResponse getStatus(UUID storeId) {
        return SyncStatusResponse.builder()
                .serverTime(Instant.now())
                .status("ONLINE")
                .storeId(storeId)
                .version("1.0.0")
                .build();
    }

    @Transactional(readOnly = true)
    public SyncChangesResponse getChangesSince(UUID storeId, Instant since, UUID warehouseId, int page, int size) {
        Instant serverTime = Instant.now();
        int safePage = Math.max(0, page);
        int safeSize = (size <= 0 || size > 500) ? 100 : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Instant effectiveSince = since != null ? since : Instant.EPOCH;

        Page<Product> productPage = productRepository.findChangesSince(storeId, effectiveSince, pageable);
        Page<Customer> customerPage = customerRepository.findChangesSince(storeId, effectiveSince, pageable);
        Page<Sale> salePage = saleRepository.findChangesSince(storeId, effectiveSince, pageable);
        Page<Installment> installmentPage = installmentRepository.findChangesSince(storeId, effectiveSince, pageable);
        Page<InstallmentPayment> paymentPage = installmentPaymentRepository.findChangesSince(storeId, effectiveSince, pageable);

        boolean hasMore = productPage.hasNext() || customerPage.hasNext() || salePage.hasNext()
                || installmentPage.hasNext() || paymentPage.hasNext();

        List<SyncDeletionMarker> deletions = new ArrayList<>();
        List<SyncProductItem> products = new ArrayList<>();
        List<SyncStockItem> stocks = new ArrayList<>();
        boolean viewCost = canViewCost();

        for (Product p : productPage.getContent()) {
            if (p.getDeletedAt() != null) {
                deletions.add(SyncDeletionMarker.builder()
                        .entityType("PRODUCT")
                        .entityId(p.getId())
                        .deletedAt(p.getDeletedAt())
                        .build());
            } else {
                products.add(SyncProductItem.builder()
                        .id(p.getId())
                        .sku(p.getSku())
                        .barcode(p.getBarcode())
                        .nameAr(p.getNameAr())
                        .nameFr(p.getNameFr())
                        .category(p.getCategory() != null ? p.getCategory().getNameAr() : null)
                        .salePrice(p.getRetailPrice())
                        .costPrice(viewCost ? p.getPurchasePrice() : null)
                        .isAppliance(p.isHasSerialNumber() || "APPLIANCE".equalsIgnoreCase(p.getProductType()))
                        .active(p.isActive())
                        .build());

                List<StockBalance> sbs = warehouseId != null
                        ? stockBalanceRepository.findByStoreIdAndWarehouseId(storeId, warehouseId)
                        : stockBalanceRepository.findByProductId(p.getId());
                for (StockBalance sb : sbs) {
                    if (sb.getProduct().getId().equals(p.getId())) {
                        stocks.add(SyncStockItem.builder()
                                .productId(p.getId())
                                .warehouseId(sb.getWarehouse().getId())
                                .quantity(BigDecimal.valueOf(sb.getQuantityAvailable()))
                                .reservedQuantity(BigDecimal.valueOf(sb.getQuantityPhysical() - sb.getQuantityAvailable()))
                                .build());
                    }
                }
            }
        }

        List<SyncCustomerItem> customers = new ArrayList<>();
        for (Customer c : customerPage.getContent()) {
            if (c.getDeletedAt() != null) {
                deletions.add(SyncDeletionMarker.builder()
                        .entityType("CUSTOMER")
                        .entityId(c.getId())
                        .deletedAt(c.getDeletedAt())
                        .build());
            } else {
                customers.add(SyncCustomerItem.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .phone(c.getPhone1())
                        .balance(c.getCreditBalance())
                        .creditLimit(c.getCreditLimit())
                        .build());
            }
        }

        List<SyncSaleItem> sales = new ArrayList<>();
        for (Sale s : salePage.getContent()) {
            if (s.getDeletedAt() != null) {
                deletions.add(SyncDeletionMarker.builder()
                        .entityType("SALE")
                        .entityId(s.getId())
                        .deletedAt(s.getDeletedAt())
                        .build());
            } else {
                sales.add(SyncSaleItem.builder()
                        .id(s.getId())
                        .invoiceNumber(s.getInvoiceNumber())
                        .customerId(s.getCustomer() != null ? s.getCustomer().getId() : null)
                        .customerName(s.getCustomer() != null ? s.getCustomer().getName() : null)
                        .totalAmount(s.getGrandTotal())
                        .paidAmount(s.getAmountPaid())
                        .paymentStatus(s.getPaymentStatus())
                        .saleType(s.getSaleType())
                        .createdAt(s.getCreatedAt())
                        .updatedAt(s.getUpdatedAt())
                        .build());
            }
        }

        List<SyncInstallmentItem> installments = new ArrayList<>();
        for (Installment i : installmentPage.getContent()) {
            if (i.getDeletedAt() != null) {
                deletions.add(SyncDeletionMarker.builder()
                        .entityType("INSTALLMENT")
                        .entityId(i.getId())
                        .deletedAt(i.getDeletedAt())
                        .build());
            } else {
                installments.add(SyncInstallmentItem.builder()
                        .id(i.getId())
                        .planId(i.getPlanId())
                        .installmentNumber(i.getInstallmentNumber())
                        .dueDate(i.getDueDate())
                        .amountDue(i.getAmountDue())
                        .amountPaid(i.getAmountPaid())
                        .status(i.getStatus())
                        .updatedAt(i.getUpdatedAt())
                        .build());
            }
        }

        List<SyncPaymentItem> payments = new ArrayList<>();
        for (InstallmentPayment p : paymentPage.getContent()) {
            if (p.getDeletedAt() != null) {
                deletions.add(SyncDeletionMarker.builder()
                        .entityType("PAYMENT")
                        .entityId(p.getId())
                        .deletedAt(p.getDeletedAt())
                        .build());
            } else {
                payments.add(SyncPaymentItem.builder()
                        .id(p.getId())
                        .installmentId(p.getInstallmentId())
                        .amount(p.getAmount())
                        .paymentDate(p.getPaymentDate())
                        .paymentMethod(p.getPaymentMethod())
                        .updatedAt(p.getUpdatedAt())
                        .build());
            }
        }

        return SyncChangesResponse.builder()
                .serverTime(serverTime)
                .since(since)
                .hasMore(hasMore)
                .page(safePage)
                .size(safeSize)
                .products(products)
                .stocks(stocks)
                .customers(customers)
                .sales(sales)
                .installments(installments)
                .payments(payments)
                .deletions(deletions)
                .build();
    }

    private boolean canViewCost() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a ->
                "PRODUCT_COST".equals(a.getAuthority()) ||
                "ROLE_OWNER".equals(a.getAuthority()) ||
                "ROLE_ADMIN".equals(a.getAuthority()) ||
                "ROLE_MANAGER".equals(a.getAuthority()));
    }
}
