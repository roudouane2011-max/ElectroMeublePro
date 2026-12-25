package com.electrofurniture.retail.sales.service;

import com.electrofurniture.retail.cash.entity.CashRegister;
import com.electrofurniture.retail.cash.service.CashRegisterService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.customers.service.CustomerService;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.ContractItemRequest;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.CreateCreditContractRequest;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.GuarantorRequest;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.CreditContractResponse;
import com.electrofurniture.retail.installments.service.CreditContractService;
import com.electrofurniture.retail.inventory.service.InventoryService;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.sales.dto.SaleDtos.*;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.sales.entity.SaleItem;
import com.electrofurniture.retail.sales.entity.SalePayment;
import com.electrofurniture.retail.sales.repository.SaleRepository;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SaleService {

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final ProductSerialNumberRepository serialNumberRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final StoreRepository storeRepository;
    private final InventoryService inventoryService;
    private final CashRegisterService cashRegisterService;
    private final CreditContractService creditContractService;
    private final com.electrofurniture.retail.accounting.service.CentralizedPostingEngine postingEngine;

    @PreAuthorize("hasAuthority('SALE_CREATE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public SaleResponse createSale(UUID storeId, CreateSaleRequest request, User currentUser) {

        // ── Idempotency ──
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            Optional<Sale> existing = saleRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existing.isPresent()) {
                return toResponse(existing.orElseThrow());
            }
        }

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        // ── Customer (optional for cash, required for credit/installment) ──
        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepository.findByIdAndStoreId(request.getCustomerId(), storeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));
        }

        // ── Determine saleType ──
        String saleType = resolveSaleType(request, customer);

        // ── Build Sale header ──
        Sale sale = new Sale();
        sale.setStore(store);
        sale.setCustomer(customer);
        sale.setSeller(currentUser);
        sale.setNotes(request.getNotes());
        sale.setIdempotencyKey(request.getIdempotencyKey());
        sale.setSaleType(saleType);
        sale.setDeliveryFee(request.getDeliveryFee() != null ? request.getDeliveryFee() : BigDecimal.ZERO);

        // ── Invoice number ──
        Long seq = saleRepository.getNextInvoiceSequence();
        String invoiceNumber = String.format("INV-%s-%06d",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")), seq);
        sale.setInvoiceNumber(invoiceNumber);

        // ── Process items ──
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;

        for (SaleItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .filter(p -> p.getStore().getId().equals(storeId) && p.getDeletedAt() == null)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", itemReq.getProductId()));

            int qty = itemReq.getQuantity();
            BigDecimal effectiveCatalogPrice = product.getEffectivePrice()
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            BigDecimal unitPrice;
            if (itemReq.getUnitPrice() != null) {
                unitPrice = itemReq.getUnitPrice().setScale(2, java.math.RoundingMode.HALF_UP);
                var secCtx = org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
                boolean isOwnerOrManager = secCtx != null && secCtx.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER")
                                   || a.getAuthority().equals("ROLE_MANAGER"));

                // ── Guard 1: price below catalog (promo-expired or no discount right) ──
                if (unitPrice.compareTo(effectiveCatalogPrice) < 0) {
                    boolean canDiscount = isOwnerOrManager || (secCtx != null && secCtx.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("SALE_DISCOUNT_OVERRIDE")));
                    if (!canDiscount) {
                        log.warn("Promotion on product {} is not active/valid; falling back to effective catalog price {}",
                                product.getSku(), effectiveCatalogPrice);
                        unitPrice = effectiveCatalogPrice;
                    }
                }

                // ── Guard 2: below-cost check ──
                BigDecimal purchasePrice = product.getPurchasePrice() != null
                        ? product.getPurchasePrice().setScale(2, java.math.RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                if (purchasePrice.compareTo(BigDecimal.ZERO) > 0
                        && unitPrice.compareTo(purchasePrice) < 0) {
                    boolean canSellBelowCost = isOwnerOrManager || (secCtx != null && secCtx.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("SALE_BELOW_COST")));
                    if (!canSellBelowCost) {
                        throw new com.electrofurniture.retail.common.exception.BusinessException(
                                "SALE_BELOW_COST_DENIED",
                                "لا يمكن البيع بسعر أقل من سعر التكلفة بدون صلاحية SALE_BELOW_COST للمنتج: " + product.getSku());
                    }
                }
            } else {
                unitPrice = effectiveCatalogPrice;
            }
            BigDecimal discount = itemReq.getDiscountAmount() != null
                    ? itemReq.getDiscountAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty)).subtract(discount);

            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(product);
            item.setQuantity(qty);
            item.setUnitPrice(unitPrice);
            item.setSalePriceSnapshot(product.getRetailPrice());
            item.setPurchaseCostSnapshot(product.getPurchasePrice() != null ? product.getPurchasePrice() : BigDecimal.ZERO);
            item.setDiscountAmount(discount);
            item.setTaxAmount(BigDecimal.ZERO);
            item.setLineTotal(lineTotal);

            // Serial number handling
            if (itemReq.getSerialNumber() != null && !itemReq.getSerialNumber().isBlank()) {
                ProductSerialNumber sn = serialNumberRepository.findBySerialNumber(itemReq.getSerialNumber())
                        .orElseThrow(() -> new BusinessException("SERIAL_NOT_FOUND",
                                "Serial number not found: " + itemReq.getSerialNumber()));
                if (!"IN_STOCK".equals(sn.getSerialStatus())) {
                    throw new BusinessException("SERIAL_NOT_AVAILABLE",
                            "Serial " + sn.getSerialNumber() + " is already " + sn.getSerialStatus());
                }
                sn.setSerialStatus("SOLD");
                sn.setSoldAt(Instant.now());
                if (customer != null) sn.setCustomerId(customer.getId());
                serialNumberRepository.save(sn);
                item.setSerialNumber(sn);
            }

            sale.getItems().add(item);
            subtotal = subtotal.add(lineTotal);
            totalDiscount = totalDiscount.add(discount);
        }

        sale.setSubtotal(subtotal.setScale(2, java.math.RoundingMode.HALF_UP));
        sale.setDiscountAmount(totalDiscount.setScale(2, java.math.RoundingMode.HALF_UP));
        BigDecimal grandTotal = subtotal.add(sale.getDeliveryFee()).setScale(2, java.math.RoundingMode.HALF_UP);
        sale.setGrandTotal(grandTotal);

        // ── Process payments ──
        BigDecimal paidAmount = BigDecimal.ZERO;
        if (request.getPayments() != null) {
            for (SalePaymentRequest payReq : request.getPayments()) {
                SalePayment payment = new SalePayment();
                payment.setSale(sale);
                payment.setPaymentMethod(payReq.getPaymentMethod());
                payment.setAmount(payReq.getAmount());
                payment.setReference(payReq.getReference());
                payment.setCreatedBy(currentUser);
                sale.getPayments().add(payment);

                paidAmount = paidAmount.add(payReq.getAmount());

                if ("CASH".equalsIgnoreCase(payReq.getPaymentMethod())) {
                    Optional<CashRegister> openRegister =
                            cashRegisterService.findOpenRegisterForStore(storeId, currentUser.getId());
                    openRegister.ifPresent(reg -> cashRegisterService.recordCashMovement(
                            reg.getId(), "SALE_CASH", payReq.getAmount(), "SALE",
                            null, "Sale " + invoiceNumber, currentUser));
                }
            }
        }
        sale.setAmountPaid(paidAmount);
        BigDecimal remaining = grandTotal.subtract(paidAmount);
        sale.setAmountRemaining(remaining.compareTo(BigDecimal.ZERO) > 0 ? remaining : BigDecimal.ZERO);

        // ── Payment status ──
        if ("INSTALLMENT".equals(saleType)) {
            sale.setPaymentStatus("INSTALLMENT");
        } else if (sale.getAmountRemaining().compareTo(BigDecimal.ZERO) == 0) {
            sale.setPaymentStatus("PAID");
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            sale.setPaymentStatus("PARTIAL");
        } else {
            sale.setPaymentStatus("UNPAID");
        }

        sale.setStatus("CONFIRMED");
        sale.setConfirmedAt(Instant.now());
        sale.setConfirmedBy(currentUser);

        sale = saleRepository.save(sale);

        // ── Stock deduction: EXACTLY ONCE per sale item ──
        for (SaleItem item : sale.getItems()) {
            inventoryService.recordMovement(
                    storeId,
                    item.getProduct().getId(),
                    request.getWarehouseId(),
                    "SALE",
                    -item.getQuantity(),
                    item.getPurchaseCostSnapshot(),
                    "SALE",
                    sale.getId(),
                    "Sale " + invoiceNumber,
                    currentUser);
        }

        // ── Customer ledger handling per saleType ──
        if ("INSTALLMENT".equals(saleType)) {
            if (customer == null) {
                throw new BusinessException("CUSTOMER_REQUIRED",
                        "Customer is required for installment sales");
            }
            handleInstallmentSale(storeId, sale, request.getInstallmentPlan(), customer, currentUser);
        } else if ("CREDIT".equals(saleType)) {
            if (customer == null) {
                throw new BusinessException("CUSTOMER_REQUIRED",
                        "Customer is required for credit sales");
            }
            if (sale.getAmountRemaining().compareTo(BigDecimal.ZERO) > 0) {
                customerService.updateBalanceAndRecordTransaction(
                        customer.getId(), "SALE", sale.getAmountRemaining(),
                        invoiceNumber, sale.getId(),
                        "مبيعات آجل فاتورة " + invoiceNumber, currentUser);
            }
        }
        // CASH: no customer ledger entry needed

        // Reload to include creditContractId that may have been set by installment handler
        sale = saleRepository.save(sale);

        // SCF Double-entry posting for direct sales (Installment sales are posted via CreditContractService)
        if (!"INSTALLMENT".equals(saleType)) {
            try {
                postingEngine.postDirectSale(
                        sale.getId(),
                        invoiceNumber,
                        LocalDate.now(),
                        storeId,
                        customer != null ? customer.getId() : null,
                        customer != null ? customer.getName() : "عميل نقدي",
                        grandTotal,
                        BigDecimal.ZERO,
                        grandTotal,
                        currentUser != null ? currentUser.getId() : null
                );
            } catch (Exception ex) {
                log.warn("Could not post direct sale {} to SCF accounting: {}", invoiceNumber, ex.getMessage());
            }
        }

        log.info("Sale confirmed: {} type={} grandTotal={} paid={} remaining={} by {}",
                invoiceNumber, saleType, grandTotal, paidAmount, sale.getAmountRemaining(),
                currentUser.getUsername());

        return toResponse(sale);
    }

    /**
     * Unified installment path: delegates to CreditContractService.
     * This creates CreditContract + items + schedule + audit in the SAME transaction.
     */
    private void handleInstallmentSale(UUID storeId, Sale sale,
                                       InstallmentPlanRequest planReq,
                                       Customer customer, User currentUser) {

        if (planReq == null) {
            throw new BusinessException("INSTALLMENT_PLAN_REQUIRED",
                    "Installment plan details are required for INSTALLMENT sales");
        }

        BigDecimal cashPrice = sale.getGrandTotal();
        BigDecimal downPayment = planReq.getDownPayment() != null ? planReq.getDownPayment() : BigDecimal.ZERO;

        if (downPayment.compareTo(cashPrice) > 0) {
            throw new BusinessException("INVALID_DOWN_PAYMENT",
                    "Down payment cannot exceed total amount");
        }

        // Build CreditContract request from POS data
        CreateCreditContractRequest contractReq = new CreateCreditContractRequest();
        contractReq.setCustomerId(customer.getId());
        contractReq.setSaleId(sale.getId());
        contractReq.setCashPrice(cashPrice);
        if ("PERCENTAGE_INCREASE".equalsIgnoreCase(planReq.getPricingRule())
                && planReq.getIncreasePercent() != null
                && planReq.getIncreasePercent().compareTo(BigDecimal.ZERO) > 0) {
            contractReq.setPricingRule("PERCENTAGE_INCREASE");
            contractReq.setIncreaseAmount(planReq.getIncreasePercent());
        } else if ("FIXED_INCREASE".equalsIgnoreCase(planReq.getPricingRule())
                && planReq.getIncreaseFixed() != null
                && planReq.getIncreaseFixed().compareTo(BigDecimal.ZERO) > 0) {
            contractReq.setPricingRule("FIXED_INCREASE");
            contractReq.setIncreaseAmount(planReq.getIncreaseFixed());
        } else {
            contractReq.setPricingRule("NO_INCREASE");
            contractReq.setIncreaseAmount(BigDecimal.ZERO);
        }

        contractReq.setDownPayment(downPayment);
        contractReq.setNumInstallments(planReq.getNumInstallments() > 0 ? planReq.getNumInstallments() : 12);
        contractReq.setFrequency(planReq.getFrequency() != null ? planReq.getFrequency() : "MONTHLY");
        contractReq.setFirstDueDate(planReq.getFirstDueDate() != null
                ? planReq.getFirstDueDate() : LocalDate.now().plusMonths(1));

        // Copy items from sale to contract
        List<ContractItemRequest> contractItems = new ArrayList<>();
        for (SaleItem si : sale.getItems()) {
            ContractItemRequest ci = new ContractItemRequest();
            ci.setProductId(si.getProductId());
            ci.setQuantity(si.getQuantity());
            ci.setUnitPrice(si.getUnitPrice());
            contractItems.add(ci);
        }
        contractReq.setItems(contractItems);

        // Guarantor (optional)
        if (planReq.getGuarantorName() != null && !planReq.getGuarantorName().isBlank()) {
            GuarantorRequest g = new GuarantorRequest();
            g.setName(planReq.getGuarantorName());
            g.setPhone(planReq.getGuarantorPhone());
            g.setIdDocumentNumber(planReq.getGuarantorIdNumber());
            g.setRelationship(planReq.getGuarantorRelationship());
            contractReq.setGuarantor(g);
        }

        // Manager override for credit-limit breach
        if (Boolean.TRUE.equals(planReq.getOverrideLimit())) {
            contractReq.setOverrideLimit(true);
            contractReq.setOverrideReason(planReq.getOverrideReason() != null
                    ? planReq.getOverrideReason() : "Manager approval via POS");
        }

        contractReq.setNotes("Created from POS sale " + sale.getInvoiceNumber());

        // Delegate to CreditContractService — same transaction
        CreditContractResponse contract = creditContractService.createContract(
                storeId, contractReq, currentUser);

        // Back-link sale → contract
        sale.setCreditContractId(contract.getId());

        log.info("Installment contract {} linked to sale {} (financed={})",
                contract.getContractNumber(), sale.getInvoiceNumber(), contract.getFinancedAmount());
    }

    /**
     * Infer saleType if caller didn't specify:
     *  - INSTALLMENT if installmentPlan is present
     *  - CREDIT if customer present AND (payments missing OR total paid < grandTotal)
     *  - CASH otherwise
     */
    private String resolveSaleType(CreateSaleRequest request, Customer customer) {
        if (request.getSaleType() != null && !request.getSaleType().isBlank()) {
            return request.getSaleType().toUpperCase();
        }
        if (request.getInstallmentPlan() != null) {
            return "INSTALLMENT";
        }
        BigDecimal total = BigDecimal.ZERO;
        if (request.getItems() != null) {
            for (SaleItemRequest it : request.getItems()) {
                BigDecimal p = it.getUnitPrice() != null ? it.getUnitPrice() : BigDecimal.ZERO;
                BigDecimal d = it.getDiscountAmount() != null ? it.getDiscountAmount() : BigDecimal.ZERO;
                total = total.add(p.multiply(BigDecimal.valueOf(it.getQuantity())).subtract(d));
            }
        }
        if (request.getDeliveryFee() != null) total = total.add(request.getDeliveryFee());

        BigDecimal paid = BigDecimal.ZERO;
        if (request.getPayments() != null) {
            for (SalePaymentRequest p : request.getPayments()) {
                if (p.getAmount() != null) paid = paid.add(p.getAmount());
            }
        }
        if (customer != null && paid.compareTo(total) < 0) {
            return "CREDIT";
        }
        return "CASH";
    }

    @PreAuthorize("hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public Page<SaleResponse> searchSales(UUID storeId, UUID customerId, String status,
                                          String search, Pageable pageable) {
        return saleRepository.searchSales(storeId, customerId, status, search, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public SaleResponse getSale(UUID storeId, UUID saleId) {
        Sale sale = saleRepository.findByIdAndStoreId(saleId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        return toResponse(sale);
    }

    @PreAuthorize("hasAuthority('SALE_VOID') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public SaleResponse voidSale(UUID storeId, UUID saleId, UUID defaultWarehouseId,
                                 VoidSaleRequest request, User currentUser) {
        Sale sale = saleRepository.findByIdAndStoreId(saleId, storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));

        if ("VOID".equals(sale.getStatus())) {
            throw new BusinessException("ALREADY_VOID", "Sale is already voided");
        }

        sale.setStatus("VOID");
        sale.setVoidReason(request.getReason());
        sale.setDeletedAt(Instant.now());
        sale.setDeletedBy(currentUser);

        // Reverse stock
        for (SaleItem item : sale.getItems()) {
            inventoryService.recordMovement(
                    storeId,
                    item.getProduct().getId(),
                    defaultWarehouseId,
                    "RETURN_IN",
                    item.getQuantity(),
                    item.getPurchaseCostSnapshot(),
                    "VOID_SALE",
                    sale.getId(),
                    "إلغاء فاتورة " + sale.getInvoiceNumber(),
                    currentUser);

            if (item.getSerialNumber() != null) {
                ProductSerialNumber sn = item.getSerialNumber();
                sn.setSerialStatus("IN_STOCK");
                sn.setSoldAt(null);
                sn.setCustomerId(null);
                serialNumberRepository.save(sn);
            }
        }

        // Reverse customer debt (sale-level only; credit contract reversal is separate)
        if (sale.getCustomer() != null && sale.getAmountRemaining().compareTo(BigDecimal.ZERO) > 0) {
            customerService.updateBalanceAndRecordTransaction(
                    sale.getCustomer().getId(), "RETURN",
                    sale.getAmountRemaining().negate(),
                    "VOID-" + sale.getInvoiceNumber(), sale.getId(),
                    "إلغاء فاتورة " + sale.getInvoiceNumber(), currentUser);
        }

        sale = saleRepository.save(sale);
        log.warn("Sale voided: {} by {} reason: {}",
                sale.getInvoiceNumber(), currentUser.getUsername(), request.getReason());
        return toResponse(sale);
    }

    public SaleResponse toResponse(Sale sale) {
        return SaleResponse.builder()
                .id(sale.getId())
                .storeId(sale.getStoreId())
                .customerId(sale.getCustomerId())
                .customerName(sale.getCustomerName())
                .sellerId(sale.getSellerId())
                .sellerUsername(sale.getSellerUsername())
                .invoiceNumber(sale.getInvoiceNumber())
                .status(sale.getStatus())
                .saleType(sale.getSaleType())
                .paymentStatus(sale.getPaymentStatus())
                .subtotal(sale.getSubtotal())
                .discountAmount(sale.getDiscountAmount())
                .taxAmount(sale.getTaxAmount())
                .deliveryFee(sale.getDeliveryFee())
                .grandTotal(sale.getGrandTotal())
                .amountPaid(sale.getAmountPaid())
                .amountRemaining(sale.getAmountRemaining())
                .creditContractId(sale.getCreditContractId())
                .notes(sale.getNotes())
                .saleDate(sale.getSaleDate())
                .items((sale.getItems() != null ? sale.getItems() : java.util.Collections.<SaleItem>emptyList())
                        .stream().map(i -> SaleItemResponse.builder()
                                .id(i.getId())
                                .productId(i.getProductId())
                                .productSku(i.getProductSku())
                                .productNameAr(i.getProductNameAr())
                                .serialNumberId(i.getSerialNumberId())
                                .serialNumber(i.getSerialNumberValue())
                                .quantity(i.getQuantity())
                                .unitPrice(i.getUnitPrice())
                                .discountAmount(i.getDiscountAmount())
                                .taxAmount(i.getTaxAmount())
                                .lineTotal(i.getLineTotal())
                                .build()).toList())
                .payments((sale.getPayments() != null ? sale.getPayments() : java.util.Collections.<SalePayment>emptyList())
                        .stream().map(p -> SalePaymentResponse.builder()
                                .id(p.getId())
                                .paymentMethod(p.getPaymentMethod())
                                .amount(p.getAmount())
                                .reference(p.getReference())
                                .paymentDate(p.getPaymentDate())
                                .createdByUsername(p.getCreatedByUsername())
                                .build()).toList())
                .build();
    }
}