package com.electrofurniture.retail.stores.service;

import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.Permission;
import com.electrofurniture.retail.users.entity.Role;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.PermissionRepository;
import com.electrofurniture.retail.users.repository.RoleRepository;
import com.electrofurniture.retail.users.repository.UserRepository;
import com.electrofurniture.retail.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SetupService {

    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;

    public boolean isInitialized() {
        return storeRepository.count() > 0;
    }

    public Optional<Store> getPrimaryStore() {
        return storeRepository.findAll().stream().findFirst();
    }

    @Transactional
    public SetupResult initialize(SetupRequest request) {
        if (isInitialized()) {
            throw new BusinessException("ALREADY_INITIALIZED", "Store is already initialized");
        }

        // 1. Create store
        Store store = new Store();
        store.setName(request.getStoreName());
        store.setPhone(request.getStorePhone());
        store.setAddress(request.getStoreAddress());
        store = storeRepository.save(store);

        // 2. Create system roles
        createSystemRoles(store);

        // 3. Create admin user with OWNER role
        Role ownerRole = roleRepository.findByNameAndStoreId("OWNER", store.getId())
            .orElseThrow();

        User admin = new User();
        admin.setStore(store);
        admin.setUsername(request.getAdminUsername());
        admin.setFullName(request.getAdminFullName());
        admin.setPasswordHash(passwordEncoder.encode(request.getAdminPassword()));
        admin.setActive(true);
        admin.setRoles(Set.of(ownerRole));
        admin = userRepository.save(admin);

        log.info("Store initialized: {} | Admin: {}", store.getId(), admin.getUsername());
        return new SetupResult(store.getId(), admin.getId());
    }

    private void createSystemRoles(Store store) {
        List<Permission> allPermissions = permissionRepository.findAll();
        Map<String, Permission> permMap = new HashMap<>();
        for (Permission p : allPermissions) {
            permMap.put(p.getCode(), p);
        }

        // OWNER - all permissions
        createRole(store, "OWNER", "Full access to everything", true,
            new HashSet<>(allPermissions));

        // MANAGER - all except system admin
        Set<Permission> managerPerms = new HashSet<>(allPermissions);
        managerPerms.removeIf(p -> Set.of("USER_DELETE","ROLE_MANAGE","DEVICE_MANAGE","BACKUP_MANAGE","SETTINGS_UPDATE").contains(p.getCode()));
        createRole(store, "MANAGER", "Full operational access", true, managerPerms);

        // SELLER
        Set<Permission> sellerPerms = java.util.Arrays.asList(
            permMap.get("PRODUCT_VIEW"), permMap.get("STOCK_VIEW"),
            permMap.get("SALE_CREATE"), permMap.get("SALE_VIEW_OWN"),
            permMap.get("PAYMENT_CREATE"), permMap.get("CUSTOMER_VIEW"),
            permMap.get("CUSTOMER_CREATE"), permMap.get("INSTALLMENT_VIEW"),
            permMap.get("INSTALLMENT_PAY"), permMap.get("WARRANTY_VIEW"),
            permMap.get("DELIVERY_VIEW"), permMap.get("RETURN_VIEW"),
            permMap.get("REPORT_SALES"), permMap.get("EXPENSE_VIEW")
        ).stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        createRole(store, "SELLER", "Sales operations", true, sellerPerms);

        // CASHIER
        Set<Permission> cashierPerms = java.util.Arrays.asList(
            permMap.get("PRODUCT_VIEW"), permMap.get("STOCK_VIEW"),
            permMap.get("SALE_CREATE"), permMap.get("SALE_VIEW"),
            permMap.get("PAYMENT_CREATE"), permMap.get("PAYMENT_VIEW"),
            permMap.get("CUSTOMER_VIEW"), permMap.get("CUSTOMER_CREATE"),
            permMap.get("RETURN_CREATE"), permMap.get("RETURN_VIEW"),
            permMap.get("INSTALLMENT_PAY"), permMap.get("CASH_REGISTER_OPEN"),
            permMap.get("CASH_REGISTER_CLOSE"), permMap.get("EXPENSE_CREATE"),
            permMap.get("EXPENSE_VIEW")
        ).stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        createRole(store, "CASHIER", "Cash and payment operations", true, cashierPerms);

        // STOCK_MANAGER
        Set<Permission> stockPerms = java.util.Arrays.asList(
            permMap.get("PRODUCT_VIEW"), permMap.get("PRODUCT_CREATE"), permMap.get("PRODUCT_UPDATE"),
            permMap.get("PRODUCT_VIEW_COST"), permMap.get("STOCK_VIEW"), permMap.get("STOCK_ADJUST"),
            permMap.get("STOCK_TRANSFER"), permMap.get("PURCHASE_VIEW"), permMap.get("PURCHASE_CREATE"),
            permMap.get("PURCHASE_CONFIRM"), permMap.get("SUPPLIER_VIEW"),
            permMap.get("SUPPLIER_CREATE"), permMap.get("SUPPLIER_UPDATE"),
            permMap.get("REPORT_STOCK"), permMap.get("REPORT_SUPPLIERS"),
            permMap.get("WARRANTY_VIEW"), permMap.get("WARRANTY_MANAGE")
        ).stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        createRole(store, "STOCK_MANAGER", "Inventory and purchasing", true, stockPerms);

        // DELIVERY
        Set<Permission> deliveryPerms = java.util.Arrays.asList(
            permMap.get("DELIVERY_VIEW"), permMap.get("DELIVERY_MANAGE"),
            permMap.get("DELIVERY_UPDATE_STATUS"), permMap.get("CUSTOMER_VIEW")
        ).stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        createRole(store, "DELIVERY", "Delivery operations", true, deliveryPerms);

        // INSTALLMENT_SELLER (بائع التقسيط)
        Set<Permission> installmentSellerPerms = java.util.Arrays.asList(
            permMap.get("PRODUCT_VIEW"), permMap.get("STOCK_VIEW"),
            permMap.get("CUSTOMER_VIEW"), permMap.get("CUSTOMER_CREATE"), permMap.get("CUSTOMER_UPDATE"),
            permMap.get("CREDIT_VIEW"), permMap.get("CREDIT_CREATE"),
            permMap.get("INSTALLMENT_VIEW"), permMap.get("INSTALLMENT_PAY"),
            permMap.get("SALE_CREATE"), permMap.get("SALE_VIEW_OWN"),
            permMap.get("WARRANTY_VIEW")
        ).stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        createRole(store, "INSTALLMENT_SELLER", "بائع التقسيط والائتمان المخصص", true, installmentSellerPerms);
    }

    private Role createRole(Store store, String name, String desc, boolean system, Set<Permission> perms) {
        Role role = new Role();
        role.setStore(store);
        role.setName(name);
        role.setDescription(desc);
        role.setSystemRole(system);
        role.setPermissions(perms);
        return roleRepository.save(role);
    }

    public record SetupResult(UUID storeId, UUID adminUserId) {}
}
