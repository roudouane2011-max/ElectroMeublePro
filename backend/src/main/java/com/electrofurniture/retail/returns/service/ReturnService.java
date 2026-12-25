package com.electrofurniture.retail.returns.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.customers.service.CustomerService;
import com.electrofurniture.retail.inventory.service.InventoryService;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.products.repository.ProductSerialNumberRepository;
import com.electrofurniture.retail.returns.dto.ReturnDtos.*;
import com.electrofurniture.retail.returns.entity.SaleReturn;
import com.electrofurniture.retail.returns.entity.SaleReturnItem;
import com.electrofurniture.retail.returns.repository.SaleReturnItemRepository;
import com.electrofurniture.retail.returns.repository.SaleReturnRepository;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.sales.entity.SaleItem;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReturnService {

    private final SaleReturnRepository returnRepository;
    private final SaleReturnItemRepository returnItemRepository;
    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final ProductSerialNumberRepository serialNumberRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final InventoryService inventoryService;

    @PreAuthorize("hasAuthority('RETURN_CREATE') or hasAuthority('SALE_CREATE') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public ReturnResponse createReturn(UUID storeId, CreateReturnRequest req, User currentUser) {
        Sale sale = saleRepository.findById(req.getSaleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale", req.getSaleId()));

        if (!sale.getStoreId().equals(storeId)) {
            throw new BusinessException("SALE_NOT_IN_STORE", "Sale does not belong to this store");
        }
        if (!"CONFIRMED".equals(sale.getStatus())) {
            throw new BusinessException("SALE_NOT_CONFIRMED", "Only confirmed sales can be returned");
        }

        Map<UUID, SaleItem> saleItemsById = new HashMap<>();
        for (SaleItem si : sale.getItems()) {
            saleItemsById.put(si.getId(), si);
        }

        Long seq = returnRepository.getNextReturnSequence();
        String returnNumber = String.format("RET-%d-%06d", Year.now().getValue(), seq);

        SaleReturn saleReturn = new SaleReturn();
        saleReturn.setStoreId(storeId);
        saleReturn.setSaleId(sale.getId());
        saleReturn.setCustomerId(sale.getCustomerId());
        saleReturn.setReturnNumber(returnNumber);
        saleReturn.setReason(req.getReason());
        saleReturn.setStatus("COMPLETED");
        saleReturn.setRefundMethod(req.getRefundMethod() != null ? req.getRefundMethod() : "CASH");
        saleReturn.setCreatedBy(currentUser.getId());

        BigDecimal totalRefund = BigDecimal.ZERO;

        for (ReturnItemRequest ir : req.getItems()) {
            SaleItem si = saleItemsById.get(ir.getSaleItemId());
            if (si == null) {
                throw new BusinessException("SALE_ITEM_NOT_FOUND", "Sale item not found: " + ir.getSaleItemId());
            }

            long alreadyReturned = returnItemRepository.sumReturnedQuantityBySaleItemId(si.getId());
            int remaining = si.getQuantity() - (int) alreadyReturned;
            if (ir.getQuantity() > remaining) {
                throw new BusinessException("RETURN_EXCEEDS_SOLD",
                    "Return qty " + ir.getQuantity() + " exceeds remaining " + remaining);
            }

            BigDecimal lineTotal = si.getUnitPrice().multiply(BigDecimal.valueOf(ir.getQuantity()));

            SaleReturnItem ri = new SaleReturnItem();
            ri.setSaleReturn(saleReturn);
            ri.setSaleItemId(si.getId());
            ri.setProductId(si.getProductId());
            ri.setQuantity(ir.getQuantity());
            ri.setUnitPrice(si.getUnitPrice());
            ri.setLineTotal(lineTotal);
            ri.setCondition(ir.getCondition() != null ? ir.getCondition() : "GOOD");
            if (si.getSerialNumberId() != null) {
                ri.setSerialNumberId(si.getSerialNumberId());
            }

            saleReturn.getItems().add(ri);
            totalRefund = totalRefund.add(lineTotal);
        }

        saleReturn.setRefundAmount(totalRefund);
        saleReturn = returnRepository.save(saleReturn);

        for (SaleReturnItem ri : saleReturn.getItems()) {
            inventoryService.recordMovement(
                storeId,
                ri.getProductId(),
                req.getWarehouseId(),
                "RETURN_IN",
                ri.getQuantity(),
                null,
                "RETURN",
                saleReturn.getId(),
                "إرجاع " + returnNumber,
                currentUser
            );

            if (ri.getSerialNumberId() != null) {
                ProductSerialNumber sn = serialNumberRepository.findById(ri.getSerialNumberId()).orElse(null);
                if (sn != null) {
                    sn.setSerialStatus("RETURNED");
                    sn.setSoldAt(null);
                    serialNumberRepository.save(sn);
                }
            }
        }

        if (sale.getCustomerId() != null && sale.getAmountRemaining().compareTo(BigDecimal.ZERO) > 0) {
            customerService.updateBalanceAndRecordTransaction(
                sale.getCustomerId(),
                "RETURN",
                totalRefund.negate(),
                returnNumber,
                saleReturn.getId(),
                "إرجاع منتجات من الفاتورة " + sale.getInvoiceNumber(),
                currentUser
            );
        }

        log.info("Return created: {} for sale {} amount {} by {}",
            returnNumber, sale.getInvoiceNumber(), totalRefund, currentUser.getUsername());

        return toResponse(saleReturn, sale);
    }

    @PreAuthorize("hasAuthority('RETURN_VIEW') or hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public Page<ReturnResponse> searchReturns(UUID storeId, UUID saleId, Pageable pageable) {
        Page<SaleReturn> page = (saleId != null)
            ? returnRepository.findBySaleIdOrderByReturnDateDesc(saleId, pageable)
            : returnRepository.findByStoreIdOrderByReturnDateDesc(storeId, pageable);
        return page.map(r -> toResponse(r, saleRepository.findById(r.getSaleId()).orElse(null)));
    }

    @PreAuthorize("hasAuthority('RETURN_VIEW') or hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public ReturnResponse getReturn(UUID storeId, UUID returnId) {
        SaleReturn r = returnRepository.findById(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return", returnId));
        if (!r.getStoreId().equals(storeId)) {
            throw new ResourceNotFoundException("Return", returnId);
        }
        return toResponse(r, saleRepository.findById(r.getSaleId()).orElse(null));
    }

    private ReturnResponse toResponse(SaleReturn r, Sale sale) {
        List<ReturnItemResponse> itemDtos = new ArrayList<>();
        for (SaleReturnItem ri : r.getItems()) {
            Product p = productRepository.findById(ri.getProductId()).orElse(null);
            itemDtos.add(ReturnItemResponse.builder()
                .id(ri.getId())
                .saleItemId(ri.getSaleItemId())
                .productId(ri.getProductId())
                .productSku(p != null ? p.getSku() : null)
                .productNameAr(p != null ? p.getNameAr() : null)
                .quantity(ri.getQuantity())
                .unitPrice(ri.getUnitPrice())
                .lineTotal(ri.getLineTotal())
                .condition(ri.getCondition())
                .build());
        }

        String customerName = null;
        if (r.getCustomerId() != null) {
            customerName = customerRepository.findById(r.getCustomerId())
                .map(c -> c.getName()).orElse(null);
        }

        return ReturnResponse.builder()
            .id(r.getId())
            .returnNumber(r.getReturnNumber())
            .saleId(r.getSaleId())
            .saleInvoiceNumber(sale != null ? sale.getInvoiceNumber() : null)
            .customerId(r.getCustomerId())
            .customerName(customerName)
            .status(r.getStatus())
            .condition(r.getCondition())
            .refundAmount(r.getRefundAmount())
            .refundMethod(r.getRefundMethod())
            .reason(r.getReason())
            .returnDate(r.getReturnDate())
            .items(itemDtos)
            .build();
    }
}