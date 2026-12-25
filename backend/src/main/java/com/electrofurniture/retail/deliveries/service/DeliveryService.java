package com.electrofurniture.retail.deliveries.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.deliveries.dto.DeliveryDtos.*;
import com.electrofurniture.retail.deliveries.entity.Delivery;
import com.electrofurniture.retail.deliveries.entity.DeliveryItem;
import com.electrofurniture.retail.deliveries.entity.DeliveryStatusHistory;
import com.electrofurniture.retail.deliveries.repository.DeliveryItemRepository;
import com.electrofurniture.retail.deliveries.repository.DeliveryRepository;
import com.electrofurniture.retail.deliveries.repository.DeliveryStatusHistoryRepository;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.sales.entity.SaleItem;
import com.electrofurniture.retail.sales.repository.SaleItemRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryItemRepository deliveryItemRepository;
    private final DeliveryStatusHistoryRepository statusHistoryRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;

    @PreAuthorize("hasAuthority('DELIVERY_VIEW')")
    @Transactional(readOnly = true)
    public Page<DeliveryResponse> searchDeliveries(
            UUID storeId, String status, LocalDate scheduledDate, Pageable pageable) {
        return deliveryRepository.searchDeliveries(storeId, status, scheduledDate, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('DELIVERY_VIEW')")
    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(UUID storeId, UUID deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
        if (!delivery.getStore().getId().equals(storeId)) {
            throw new ResourceNotFoundException("Delivery", deliveryId);
        }
        return toResponse(delivery);
    }

    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    @Transactional
    public DeliveryResponse createDelivery(UUID storeId, CreateDeliveryRequest req, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Sale sale = saleRepository.findById(req.getSaleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale", req.getSaleId()));

        if (!sale.getStore().getId().equals(storeId)) {
            throw new BusinessException("INVALID_SALE", "Sale does not belong to this store");
        }

        if ("VOID".equals(sale.getStatus())) {
            throw new BusinessException("SALE_VOID", "Cannot create delivery for a voided sale");
        }

        Customer customer = sale.getCustomer();
        String customerAddress = req.getCustomerAddress() != null && !req.getCustomerAddress().isBlank()
                ? req.getCustomerAddress()
                : (customer != null ? customer.getAddress() : null);

        String customerPhone = req.getCustomerPhone() != null && !req.getCustomerPhone().isBlank()
                ? req.getCustomerPhone()
                : (customer != null ? customer.getPhone1() : null);

        String deliveryNumber = "DEL-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Delivery delivery = new Delivery();
        delivery.setStore(store);
        delivery.setSale(sale);
        delivery.setCustomer(customer);
        delivery.setDeliveryNumber(deliveryNumber);
        delivery.setCustomerAddress(customerAddress);
        delivery.setCustomerPhone(customerPhone);
        delivery.setScheduledDate(req.getScheduledDate() != null ? req.getScheduledDate() : LocalDate.now());
        delivery.setDriverName(req.getDriverName());
        delivery.setVehicle(req.getVehicle());
        delivery.setDeliveryFee(req.getDeliveryFee() != null ? req.getDeliveryFee() : BigDecimal.ZERO);
        delivery.setNotes(req.getNotes());
        delivery.setStatus("PENDING");
        delivery.setCreatedBy(currentUser);

        Delivery savedDelivery = deliveryRepository.save(delivery);

        // Populate delivery items
        List<DeliveryItem> items = new ArrayList<>();
        if (req.getItems() != null && !req.getItems().isEmpty()) {
            for (DeliveryItemRequest itemReq : req.getItems()) {
                SaleItem saleItem = saleItemRepository.findById(itemReq.getSaleItemId())
                        .orElseThrow(() -> new ResourceNotFoundException("SaleItem", itemReq.getSaleItemId()));

                Product product = productRepository.findById(itemReq.getProductId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product", itemReq.getProductId()));

                DeliveryItem di = new DeliveryItem();
                di.setDelivery(savedDelivery);
                di.setSaleItem(saleItem);
                di.setProduct(product);
                di.setQuantity(itemReq.getQuantity());
                items.add(deliveryItemRepository.save(di));
            }
        } else {
            // Default to all items from the sale
            for (SaleItem saleItem : sale.getItems()) {
                DeliveryItem di = new DeliveryItem();
                di.setDelivery(savedDelivery);
                di.setSaleItem(saleItem);
                di.setProduct(saleItem.getProduct());
                di.setQuantity(saleItem.getQuantity());
                items.add(deliveryItemRepository.save(di));
            }
        }
        savedDelivery.setItems(items);

        // Record initial status in history
        DeliveryStatusHistory history = new DeliveryStatusHistory();
        history.setDelivery(savedDelivery);
        history.setOldStatus(null);
        history.setNewStatus("PENDING");
        history.setNotes("Delivery order created");
        history.setChangedBy(currentUser);
        statusHistoryRepository.save(history);
        savedDelivery.getStatusHistory().add(history);

        log.info("Delivery order created: {} [{}] for sale {}", savedDelivery.getDeliveryNumber(), savedDelivery.getId(), sale.getInvoiceNumber());
        return toResponse(savedDelivery);
    }

    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    @Transactional
    public DeliveryResponse updateStatus(UUID storeId, UUID deliveryId, UpdateDeliveryStatusRequest req, User currentUser) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));

        if (!delivery.getStore().getId().equals(storeId)) {
            throw new ResourceNotFoundException("Delivery", deliveryId);
        }

        String oldStatus = delivery.getStatus();
        String newStatus = req.getStatus();

        delivery.setStatus(newStatus);
        if (req.getDriverName() != null) {
            delivery.setDriverName(req.getDriverName());
        }
        if (req.getVehicle() != null) {
            delivery.setVehicle(req.getVehicle());
        }

        if ("DELIVERED".equals(newStatus)) {
            delivery.setDeliveredAt(Instant.now());
        }

        delivery = deliveryRepository.save(delivery);

        DeliveryStatusHistory history = new DeliveryStatusHistory();
        history.setDelivery(delivery);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNotes(req.getNotes());
        history.setChangedBy(currentUser);
        statusHistoryRepository.save(history);
        delivery.getStatusHistory().add(history);

        log.info("Delivery {} status changed: {} -> {} by {}", delivery.getDeliveryNumber(), oldStatus, newStatus, currentUser.getUsername());
        return toResponse(delivery);
    }

    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    @Transactional
    public DeliveryResponse completeDelivery(UUID storeId, UUID deliveryId, CompleteDeliveryRequest req, User currentUser) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));

        if (!delivery.getStore().getId().equals(storeId)) {
            throw new ResourceNotFoundException("Delivery", deliveryId);
        }

        String oldStatus = delivery.getStatus();
        delivery.setStatus("DELIVERED");
        delivery.setDeliveredAt(Instant.now());
        if (req.getRecipientName() != null) {
            delivery.setRecipientName(req.getRecipientName());
        }
        if (req.getRecipientSignatureUrl() != null) {
            delivery.setRecipientSignatureUrl(req.getRecipientSignatureUrl());
        }
        if (req.getProofPhotoUrl() != null) {
            delivery.setProofPhotoUrl(req.getProofPhotoUrl());
        }

        delivery = deliveryRepository.save(delivery);

        DeliveryStatusHistory history = new DeliveryStatusHistory();
        history.setDelivery(delivery);
        history.setOldStatus(oldStatus);
        history.setNewStatus("DELIVERED");
        history.setNotes(req.getNotes() != null ? req.getNotes() : "Completed with proof of delivery");
        history.setChangedBy(currentUser);
        statusHistoryRepository.save(history);
        delivery.getStatusHistory().add(history);

        log.info("Delivery {} completed successfully with recipient {}", delivery.getDeliveryNumber(), delivery.getRecipientName());
        return toResponse(delivery);
    }

    public DeliveryResponse toResponse(Delivery d) {
        List<DeliveryItemResponse> itemResponses = d.getItems().stream()
                .map(item -> DeliveryItemResponse.builder()
                        .id(item.getId())
                        .saleItemId(item.getSaleItemId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .productSku(item.getProductSku())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());

        List<DeliveryStatusHistoryResponse> historyResponses = d.getStatusHistory().stream()
                .map(h -> DeliveryStatusHistoryResponse.builder()
                        .id(h.getId())
                        .oldStatus(h.getOldStatus())
                        .newStatus(h.getNewStatus())
                        .notes(h.getNotes())
                        .changedByUsername(h.getChangedByUsername())
                        .changedAt(h.getChangedAt())
                        .build())
                .collect(Collectors.toList());

        return DeliveryResponse.builder()
                .id(d.getId())
                .storeId(d.getStoreId())
                .saleId(d.getSaleId())
                .saleInvoiceNumber(d.getSaleInvoiceNumber())
                .customerId(d.getCustomerId())
                .customerName(d.getCustomerName())
                .deliveryNumber(d.getDeliveryNumber())
                .customerAddress(d.getCustomerAddress())
                .customerPhone(d.getCustomerPhone())
                .scheduledDate(d.getScheduledDate())
                .driverName(d.getDriverName())
                .vehicle(d.getVehicle())
                .deliveryFee(d.getDeliveryFee())
                .notes(d.getNotes())
                .status(d.getStatus())
                .recipientName(d.getRecipientName())
                .recipientSignatureUrl(d.getRecipientSignatureUrl())
                .proofPhotoUrl(d.getProofPhotoUrl())
                .deliveredAt(d.getDeliveredAt())
                .createdByUsername(d.getCreatedByUsername())
                .createdAt(d.getCreatedAt())
                .items(itemResponses)
                .statusHistory(historyResponses)
                .build();
    }
}
