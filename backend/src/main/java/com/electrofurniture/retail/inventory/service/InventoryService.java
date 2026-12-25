package com.electrofurniture.retail.inventory.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.inventory.entity.*;
import com.electrofurniture.retail.inventory.repository.*;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final StockBalanceRepository stockBalanceRepository;
    private final StockMovementRepository stockMovementRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final com.electrofurniture.retail.stores.repository.StoreRepository storeRepository;

    @Transactional
    public StockMovement recordMovement(
            UUID storeId, UUID productId, UUID warehouseId,
            String movementType, int quantityChange,
            BigDecimal unitCost, String referenceType, UUID referenceId,
            String notes, User currentUser) {

        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        Warehouse warehouse = warehouseRepository.findById(warehouseId)
            .orElseThrow(() -> new ResourceNotFoundException("Warehouse", warehouseId));

        // FIX B4+B5: lock rows for this (product, warehouse) BEFORE checking stock
        List<StockBalance> lockedBalances = stockBalanceRepository
                .lockByProductAndWarehouse(productId, warehouseId);

        boolean isOutgoing = quantityChange < 0;
        if (isOutgoing) {
            int availableInWarehouse = lockedBalances.stream()
                    .mapToInt(StockBalance::getQuantityAvailable)
                    .sum();

            int needed = Math.abs(quantityChange);
            if (availableInWarehouse < needed) {
                boolean allowNegative = currentUser.hasPermission("STOCK_ALLOW_NEGATIVE");
                if (!allowNegative) {
                    throw new BusinessException("INSUFFICIENT_STOCK",
                        "Insufficient stock in warehouse '" + warehouse.getName() +
                        "' for product " + product.getNameAr() +
                        ". Available: " + availableInWarehouse + ", Needed: " + needed);
                }
                log.warn("Negative stock allowed for product {} in warehouse {} by {}",
                        productId, warehouseId, currentUser.getId());
            }
        }

        StockMovement movement = new StockMovement();
        movement.setStoreId(storeId);
        movement.setProduct(product);
        movement.setWarehouse(warehouse);
        movement.setMovementType(movementType);
        movement.setQuantityChange(quantityChange);
        movement.setUnitCost(unitCost);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setNotes(notes);
        movement.setCreatedBy(currentUser);
        movement = stockMovementRepository.save(movement);

        updateBalanceWithLock(productId, warehouseId, quantityChange);

        log.debug("Stock movement: {} {} of product {} in wh {}",
                movementType, quantityChange, productId, warehouseId);

        return movement;
    }

    private void updateBalanceWithLock(UUID productId, UUID warehouseId, int quantityChange) {
        List<StockBalance> locked = stockBalanceRepository
                .lockByProductAndWarehouse(productId, warehouseId);

        StockBalance balance;
        if (locked.isEmpty()) {
            Product p = productRepository.findById(productId).orElseThrow();
            Warehouse w = warehouseRepository.findById(warehouseId).orElseThrow();
            balance = new StockBalance();
            balance.setProduct(p);
            balance.setWarehouse(w);
            balance.recalculateAvailable();
        } else {
            balance = locked.get(0);
        }

        balance.setQuantityPhysical(balance.getQuantityPhysical() + quantityChange);
        balance.recalculateAvailable();
        stockBalanceRepository.save(balance);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public List<StockBalance> getProductStock(UUID productId) {
        return stockBalanceRepository.findByProductId(productId);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public int getTotalAvailable(UUID productId) {
        return stockBalanceRepository.getTotalAvailable(productId);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public int getAvailableInWarehouse(UUID productId, UUID warehouseId) {
        return stockBalanceRepository.getAvailableInWarehouse(productId, warehouseId);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public List<StockBalance> getLowStockProducts(UUID storeId, int threshold) {
        return stockBalanceRepository.findLowStock(storeId, threshold);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public List<Warehouse> getWarehouses(UUID storeId) {
        return warehouseRepository.findByStoreIdAndActiveTrue(storeId);
    }

    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public Warehouse createWarehouse(UUID storeId, Warehouse warehouse) {
        com.electrofurniture.retail.stores.entity.Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));
        warehouse.setStore(store);
        warehouse.setActive(true);
        return warehouseRepository.save(warehouse);
    }

    @PreAuthorize("hasAuthority('STOCK_TRANSFER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public void transferStock(UUID storeId, UUID productId, UUID fromWarehouseId, UUID toWarehouseId,
                              int quantity, String notes, User currentUser) {
        if (quantity <= 0) {
            throw new BusinessException("INVALID_QUANTITY", "Transfer quantity must be positive");
        }
        if (fromWarehouseId.equals(toWarehouseId)) {
            throw new BusinessException("SAME_WAREHOUSE", "Source and target warehouse cannot be the same");
        }
        recordMovement(storeId, productId, fromWarehouseId, "TRANSFER_OUT", -quantity,
                null, "TRANSFER", toWarehouseId, notes, currentUser);
        recordMovement(storeId, productId, toWarehouseId, "TRANSFER_IN", quantity,
                null, "TRANSFER", fromWarehouseId, notes, currentUser);
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<StockMovement> getMovements(
            UUID storeId, UUID productId, org.springframework.data.domain.Pageable pageable) {
        if (productId != null) {
            return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId, pageable);
        }
        return stockMovementRepository.findByStoreIdOrderByCreatedAtDesc(storeId, pageable);
    }
}