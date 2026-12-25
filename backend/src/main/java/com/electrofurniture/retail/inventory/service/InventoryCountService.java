package com.electrofurniture.retail.inventory.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.inventory.dto.InventoryCountDtos.*;
import com.electrofurniture.retail.inventory.entity.*;
import com.electrofurniture.retail.inventory.repository.*;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryCountService {

    private final InventoryCountRepository countRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;

    @PreAuthorize("hasAuthority('STOCK_ADJUST') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public InventoryCountResponse createSession(UUID storeId, CreateCountRequest req, User user) {
        Warehouse wh = warehouseRepository.findById(req.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", req.getWarehouseId()));

        List<InventoryCount> active = countRepository.findByStoreIdAndWarehouseIdAndStatusIn(
                storeId, req.getWarehouseId(), List.of("DRAFT", "IN_PROGRESS"));
        if (!active.isEmpty()) {
            throw new BusinessException("ACTIVE_SESSION_EXISTS",
                    "يوجد جلسة جرد نشطة بالفعل لهذا المستودع: " + active.get(0).getCountNumber());
        }

        Long seq = countRepository.getNextCountSequence();
        String countNumber = String.format("CNT-%d-%05d", Year.now().getValue(), seq);

        InventoryCount count = new InventoryCount();
        count.setStoreId(storeId);
        count.setWarehouseId(req.getWarehouseId());
        count.setCountNumber(countNumber);
        count.setStatus("DRAFT");
        count.setNotes(req.getNotes());
        count.setStartedBy(user.getId());
        count.setStartedAt(Instant.now());

        // Snapshot current stock balances in this warehouse
        List<StockBalance> warehouseBalances = stockBalanceRepository.findAll().stream()
                .filter(b -> b.getWarehouseId() != null
                        && b.getWarehouseId().equals(req.getWarehouseId()))
                .filter(b -> Boolean.TRUE.equals(req.getIncludeZeroStock()) || b.getQuantityAvailable() != 0)
                .toList();

        int totalItems = 0;
        for (StockBalance sb : warehouseBalances) {
            InventoryCountItem item = new InventoryCountItem();
            item.setCount(count);
            item.setProductId(sb.getProductId());
            item.setExpectedQty(sb.getQuantityAvailable());
            item.setCountedQty(null);
            count.getItems().add(item);
            totalItems++;
        }
        count.setTotalItems(totalItems);

        count = countRepository.save(count);
        log.info("Inventory count started: {} at warehouse {} by {}",
                countNumber, wh.getName(), user.getUsername());

        return toResponse(count);
    }

    @PreAuthorize("hasAuthority('STOCK_ADJUST') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public InventoryCountResponse recordCount(UUID countId, RecordCountRequest req, User user) {
        InventoryCount count = countRepository.findById(countId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryCount", countId));

        if ("COMPLETED".equals(count.getStatus()) || "CANCELLED".equals(count.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "الجرد مكتمل أو ملغى");
        }

        Map<UUID, InventoryCountItem> itemMap = new HashMap<>();
        for (InventoryCountItem it : count.getItems()) {
            itemMap.put(it.getProductId(), it);
        }

        if (req.getItems() != null) {
            for (ItemCountEntry entry : req.getItems()) {
                InventoryCountItem item = itemMap.get(entry.getProductId());
                if (item == null) continue;
                item.setCountedQty(entry.getCountedQty());
                if (entry.getCountedQty() != null) {
                    item.setDifference(entry.getCountedQty() - item.getExpectedQty());
                } else {
                    item.setDifference(null);
                }
                if (entry.getNotes() != null) item.setNotes(entry.getNotes());
            }
        }
        if (req.getNotes() != null) count.setNotes(req.getNotes());
        if ("DRAFT".equals(count.getStatus())) count.setStatus("IN_PROGRESS");

        count = countRepository.save(count);
        return toResponse(count);
    }

    @PreAuthorize("hasAuthority('STOCK_ADJUST') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public InventoryCountResponse finalizeCount(UUID countId, User user) {
        InventoryCount count = countRepository.findById(countId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryCount", countId));

        if (!"IN_PROGRESS".equals(count.getStatus())) {
            throw new BusinessException("INVALID_STATUS",
                    "لا يمكن اعتماد الجرد إلا من حالة IN_PROGRESS");
        }

        int withDiff = 0, shortage = 0, surplus = 0;

        for (InventoryCountItem item : count.getItems()) {
            if (item.getCountedQty() == null) continue;
            int diff = item.getCountedQty() - item.getExpectedQty();
            if (diff == 0) continue;

            withDiff++;
            if (diff < 0) shortage += Math.abs(diff);
            else surplus += diff;

            inventoryService.recordMovement(
                    count.getStoreId(),
                    item.getProductId(),
                    count.getWarehouseId(),
                    "ADJUSTMENT",
                    diff,
                    null,
                    "INVENTORY_COUNT",
                    count.getId(),
                    "تسوية جرد " + count.getCountNumber()
                            + (item.getNotes() != null ? " — " + item.getNotes() : ""),
                    user
            );
        }

        count.setStatus("COMPLETED");
        count.setCompletedBy(user.getId());
        count.setCompletedAt(Instant.now());
        count.setItemsWithDifference(withDiff);
        count.setTotalShortageQty(shortage);
        count.setTotalSurplusQty(surplus);

        count = countRepository.save(count);
        log.info("Inventory count {} completed: {} items diff, shortage={}, surplus={}",
                count.getCountNumber(), withDiff, shortage, surplus);

        return toResponse(count);
    }

    @PreAuthorize("hasAuthority('STOCK_ADJUST') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public InventoryCountResponse cancelCount(UUID countId, User user) {
        InventoryCount count = countRepository.findById(countId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryCount", countId));
        if ("COMPLETED".equals(count.getStatus())) {
            throw new BusinessException("CANNOT_CANCEL", "الجرد المكتمل لا يمكن إلغاؤه");
        }
        count.setStatus("CANCELLED");
        return toResponse(countRepository.save(count));
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public Page<InventoryCountResponse> listCounts(UUID storeId, Pageable pageable) {
        return countRepository.findByStoreIdOrderByStartedAtDesc(storeId, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public InventoryCountResponse getCount(UUID countId) {
        return toResponse(countRepository.findById(countId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryCount", countId)));
    }

    private InventoryCountResponse toResponse(InventoryCount c) {
        List<InventoryCountItemResponse> itemDtos = new ArrayList<>();
        for (InventoryCountItem it : c.getItems()) {
            Product p = productRepository.findById(it.getProductId()).orElse(null);
            itemDtos.add(InventoryCountItemResponse.builder()
                    .id(it.getId())
                    .productId(it.getProductId())
                    .productSku(p != null ? p.getSku() : null)
                    .productNameAr(p != null ? p.getNameAr() : null)
                    .expectedQty(it.getExpectedQty())
                    .countedQty(it.getCountedQty())
                    .difference(it.getDifference())
                    .notes(it.getNotes())
                    .build());
        }

        String whName = warehouseRepository.findById(c.getWarehouseId())
                .map(Warehouse::getName).orElse(null);
        String startedByName = c.getStartedBy() != null
                ? userRepository.findById(c.getStartedBy()).map(User::getFullName).orElse(null)
                : null;

        return InventoryCountResponse.builder()
                .id(c.getId())
                .countNumber(c.getCountNumber())
                .storeId(c.getStoreId())
                .warehouseId(c.getWarehouseId())
                .warehouseName(whName)
                .status(c.getStatus())
                .notes(c.getNotes())
                .startedAt(c.getStartedAt())
                .completedAt(c.getCompletedAt())
                .startedByName(startedByName)
                .totalItems(c.getTotalItems())
                .itemsWithDifference(c.getItemsWithDifference())
                .totalShortageQty(c.getTotalShortageQty())
                .totalSurplusQty(c.getTotalSurplusQty())
                .items(itemDtos)
                .build();
    }
}