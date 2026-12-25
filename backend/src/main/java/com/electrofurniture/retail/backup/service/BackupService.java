package com.electrofurniture.retail.backup.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.backup.dto.BackupDtos.*;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.devices.dto.DeviceDtos.DeviceResponse;
import com.electrofurniture.retail.devices.service.DeviceService;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import com.electrofurniture.retail.settings.service.SettingsService;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BackupService {

    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final UserRepository userRepository;
    private final DeviceService deviceService;
    private final SettingsService settingsService;
    private final AuditService auditService;

    // Track last backup time per store
    private Map<UUID, Instant> lastBackupTracker = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('BACKUP_MANAGE') or hasAuthority('ROLE_OWNER')")
    public BackupInfoResponse getBackupInfo(UUID storeId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        long products = productRepository.countByStoreId(storeId);
        long customers = customerRepository.countByStoreId(storeId);
        long sales = saleRepository.countAllConfirmedSales(storeId);
        long users = userRepository.countByStoreId(storeId);
        List<DeviceResponse> devices = deviceService.listDevices(storeId);

        return BackupInfoResponse.builder()
                .storeId(storeId)
                .storeName(store.getName())
                .status("HEALTHY")
                .totalProducts(products)
                .totalCustomers(customers)
                .totalSales(sales)
                .totalDevices(devices.size())
                .totalUsers(users)
                .lastBackupAt(lastBackupTracker.get(storeId))
                .serverTime(Instant.now())
                .build();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('BACKUP_MANAGE') or hasAuthority('ROLE_OWNER')")
    public BackupManifest exportBackup(UUID storeId, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        UUID backupId = UUID.randomUUID();
        Instant now = Instant.now();
        SystemSettings settings = settingsService.getSettings(storeId);

        List<Product> products = productRepository.findByStoreId(storeId);
        List<ProductBackupItem> productItems = products.stream()
                .map(p -> ProductBackupItem.builder()
                        .id(p.getId())
                        .sku(p.getSku())
                        .barcode(p.getBarcode())
                        .nameAr(p.getNameAr())
                        .nameFr(p.getNameFr())
                        .salePrice(p.getRetailPrice())
                        .costPrice(p.getPurchasePrice())
                        .isAppliance(p.isHasSerialNumber() || "APPLIANCE".equalsIgnoreCase(p.getProductType()))
                        .build())
                .collect(Collectors.toList());

        List<Customer> customers = customerRepository.findByStoreId(storeId);
        List<CustomerBackupItem> customerItems = customers.stream()
                .map(c -> CustomerBackupItem.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .phone1(c.getPhone1())
                        .creditBalance(c.getCreditBalance())
                        .creditLimit(c.getCreditLimit())
                        .build())
                .collect(Collectors.toList());

        List<DeviceResponse> devices = deviceService.listDevices(storeId);

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("products", (long) productItems.size());
        counts.put("customers", (long) customerItems.size());
        counts.put("devices", (long) devices.size());
        counts.put("users", userRepository.countByStoreId(storeId));

        BackupManifest manifest = BackupManifest.builder()
                .backupId(backupId)
                .storeId(storeId)
                .storeName(store.getName())
                .exportedAt(now)
                .exportedBy(currentUser.getUsername())
                .version("1.0.0")
                .settings(settings)
                .entityCounts(counts)
                .products(productItems)
                .customers(customerItems)
                .devices(devices)
                .build();

        lastBackupTracker.put(storeId, now);

        auditService.log(storeId, currentUser, "BACKUP_EXPORTED", "BACKUP", backupId,
                null, "Exported backup with " + productItems.size() + " products and " + customerItems.size() + " customers");

        log.info("Store backup exported: id={}, store={}", backupId, storeId);
        return manifest;
    }
}
