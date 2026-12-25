package com.electrofurniture.retail.users.service;

import com.electrofurniture.retail.audit.entity.AuditLog;
import com.electrofurniture.retail.audit.repository.AuditLogRepository;
import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ConflictException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.installments.repository.CreditContractRepository;
import com.electrofurniture.retail.inventory.repository.StockMovementRepository;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.dto.UserDtos.*;
import com.electrofurniture.retail.users.entity.Permission;
import com.electrofurniture.retail.users.entity.Role;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.PermissionRepository;
import com.electrofurniture.retail.users.repository.RoleRepository;
import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StoreRepository storeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final SaleRepository saleRepository;
    private final StockMovementRepository stockMovementRepository;
    private final CreditContractRepository creditContractRepository;
    private final AuditLogRepository auditLogRepository;
    private final com.electrofurniture.retail.users.repository.PermissionRepository permissionRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public Page<UserResponse> listUsers(UUID storeId, Pageable pageable) {
        return userRepository.findByStoreId(storeId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        return toResponse(user);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public UserResponse createUser(UUID storeId, CreateUserRequest request, User currentUser) {
        if (userRepository.existsByStoreIdAndUsernameAndDeletedAtIsNull(storeId, request.getUsername())) {
            throw new ConflictException("اسم المستخدم مسجل مسبقاً: " + request.getUsername());
        }

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Set<Role> roles = new HashSet<>();
        if (request.getRoles() != null) {
            for (String roleName : request.getRoles()) {
                Role role = roleRepository.findByNameAndStoreId(roleName, storeId)
                        .or(() -> roleRepository.findByNameAndStoreId("ROLE_" + roleName, storeId))
                        .orElse(null);
                if (role != null) {
                    roles.add(role);
                }
            }
        }

        // Attach custom screen / page permissions via user-specific custom role
        if (request.getPermissions() != null && !request.getPermissions().isEmpty()) {
            String customRoleName = "CUSTOM_" + request.getUsername().toUpperCase();
            Role customRole = roleRepository.findByNameAndStoreId(customRoleName, storeId)
                    .orElseGet(() -> {
                        Role r = new Role();
                        r.setStore(store);
                        r.setName(customRoleName);
                        r.setDescription("صلاحيات وشاشات مخصصة للمستخدم " + request.getFullName());
                        r.setSystemRole(false);
                        return r;
                    });

            Set<Permission> perms = new HashSet<>();
            for (String code : request.getPermissions()) {
                permissionRepository.findByCode(code).ifPresent(perms::add);
            }
            customRole.setPermissions(perms);
            customRole = roleRepository.save(customRole);
            roles.add(customRole);
        }

        User user = new User();
        user.setStore(store);
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setActive(true);
        user.setRoles(roles);

        User saved = userRepository.save(user);

        auditService.log(storeId, currentUser, "USER_CREATED", "USER", saved.getId(),
                null, "Created user " + saved.getUsername());

        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public UserResponse updateUser(UUID userId, UpdateUserRequest request, User currentUser) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        if (request.getActive() != null) {
            user.setActive(request.getActive());
        }

        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            Set<Role> roles = new HashSet<>();
            for (String roleName : request.getRoles()) {
                Role role = roleRepository.findByNameAndStoreId(roleName, user.getStore().getId())
                        .or(() -> roleRepository.findByNameAndStoreId("ROLE_" + roleName, user.getStore().getId()))
                        .orElse(null);
                if (role != null) {
                    roles.add(role);
                }
            }
            user.setRoles(roles);
        }

        if (request.getPermissions() != null) {
            String customRoleName = "CUSTOM_" + user.getUsername().toUpperCase();
            Role customRole = roleRepository.findByNameAndStoreId(customRoleName, user.getStore().getId())
                    .orElseGet(() -> {
                        Role r = new Role();
                        r.setStore(user.getStore());
                        r.setName(customRoleName);
                        r.setDescription("صلاحيات وشاشات مخصصة للمستخدم " + user.getFullName());
                        r.setSystemRole(false);
                        return r;
                    });

            Set<Permission> perms = new HashSet<>();
            for (String code : request.getPermissions()) {
                permissionRepository.findByCode(code).ifPresent(perms::add);
            }
            customRole.setPermissions(perms);
            customRole = roleRepository.save(customRole);
            user.getRoles().add(customRole);
        }

        User saved = userRepository.save(user);

        auditService.log(user.getStore().getId(), currentUser, "USER_UPDATED", "USER", saved.getId(),
                null, "Updated user " + saved.getUsername());

        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public UserResponse toggleUserStatus(UUID userId, User currentUser) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (currentUser.getId().equals(userId)) {
            throw new BusinessException("CANNOT_DEACTIVATE_SELF", "لا يمكنك إيقاف حسابك الحالي المسجل به الدخول");
        }

        user.setActive(!user.isActive());
        User saved = userRepository.save(user);

        String action = saved.isActive() ? "USER_ACTIVATED" : "USER_DEACTIVATED";
        auditService.log(user.getStore().getId(), currentUser, action, "USER", userId,
                null, (saved.isActive() ? "تفعيل" : "إيقاف") + " المستخدم " + user.getUsername());

        return toResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public void deleteUser(UUID userId, User currentUser) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (currentUser.getId().equals(userId)) {
            throw new BusinessException("CANNOT_DELETE_SELF", "لا يمكنك حذف حسابك الحالي المسجل به الدخول");
        }

        user.setDeletedAt(Instant.now());
        user.setDeletedBy(currentUser.getId());
        user.setActive(false);
        userRepository.save(user);

        auditService.log(user.getStore().getId(), currentUser, "USER_DELETED", "USER", userId,
                "active", "deleted: " + user.getUsername());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public UserActivitySummary getUserActivitySummary(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        // 1. Sales metrics
        long salesCount = saleRepository.countConfirmedSalesBySeller(userId);
        BigDecimal totalSalesAmount = saleRepository.sumConfirmedSalesBySeller(userId);

        // 2. Stock movement metrics
        long totalMovements = stockMovementRepository.countByCreatedById(userId);
        long entriesCount = stockMovementRepository.countEntriesByCreatedById(userId);
        long exitsCount = stockMovementRepository.countExitsByCreatedById(userId);

        // 3. Installment metrics
        long creditContractsCount = creditContractRepository.countBySellerOrCreatedBy(userId);
        BigDecimal totalFinanced = creditContractRepository.sumFinancedAmountBySellerOrCreatedBy(userId);

        // 4. Recent activities from AuditLog
        Page<AuditLog> recentLogs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 25));
        List<RecentActivityItem> recentActivities = recentLogs.getContent().stream()
                .map(l -> RecentActivityItem.builder()
                        .action(l.getAction())
                        .actionArabic(mapActionToArabic(l.getAction()))
                        .entityType(l.getEntityType())
                        .details(l.getNewValue() != null ? l.getNewValue() : (l.getOldValue() != null ? l.getOldValue() : "—"))
                        .timestamp(l.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return UserActivitySummary.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .active(user.isActive())
                .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .createdAt(user.getCreatedAt())
                .lastLogin(user.getLastLogin())
                .totalSalesCount(salesCount)
                .totalSalesAmount(totalSalesAmount != null ? totalSalesAmount : BigDecimal.ZERO)
                .stockMovementsCount(totalMovements)
                .stockEntriesCount(entriesCount)
                .stockExitsCount(exitsCount)
                .creditContractsCount(creditContractsCount)
                .totalCreditFinancedAmount(totalFinanced != null ? totalFinanced : BigDecimal.ZERO)
                .recentActivities(recentActivities)
                .build();
    }

    private String mapActionToArabic(String action) {
        if (action == null) return "عملية غير محددة";
        return switch (action.toUpperCase()) {
            case "USER_LOGIN" -> "تسجيل دخول إلى النظام";
            case "USER_CREATED" -> "إنشاء مستخدم جديد";
            case "USER_UPDATED" -> "تحديث بيانات مستخدم";
            case "USER_DELETED" -> "حذف مستخدم";
            case "USER_ACTIVATED" -> "تفعيل حساب مستخدم";
            case "USER_DEACTIVATED" -> "إيقاف حساب مستخدم";
            case "PASSWORD_CHANGED" -> "تغيير كلمة المرور";
            case "PASSWORD_RESET" -> "إعادة تعيين كلمة المرور";
            case "SALE_CREATED", "CREATE_SALE" -> "إنشاء فاتورة مبيعات";
            case "SALE_CONFIRMED" -> "تأكيد واستلام فاتورة بيع";
            case "SALE_CANCELLED" -> "إلغاء فاتورة مبيعات";
            case "STOCK_ENTRY", "STOCK_IN" -> "إدخال كمية للمخزن";
            case "STOCK_EXIT", "STOCK_OUT" -> "إخراج بضاعة من المخزن";
            case "STOCK_ADJUSTMENT" -> "تسوية مخزنية";
            case "CREDIT_CREATED", "CREATE_CREDIT" -> "إنشاء عقد تقسيط جديد";
            case "INSTALLMENT_PAY", "PAYMENT_RECEIVED" -> "تسجيل دفعة قسط";
            case "CUSTOMER_CREATED" -> "إضافة عميل جديد";
            case "PRODUCT_CREATED" -> "إضافة منتج جديد";
            case "SUPPLIER_CREATED" -> "إضافة مورد جديد";
            case "SETTINGS_UPDATED" -> "تحديث إعدادات النظام";
            default -> action.replace("_", " ");
        };
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request, User currentUser) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (!currentUser.getId().equals(userId) && !currentUser.getRoles().stream().anyMatch(r -> "OWNER".equals(r.getName()))) {
            throw new BusinessException("FORBIDDEN", "You can only change your own password");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("INVALID_PASSWORD", "Current password does not match");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditService.log(user.getStore().getId(), currentUser, "PASSWORD_CHANGED", "USER", userId,
                null, "Password changed by " + currentUser.getUsername());
    }

    @Transactional
    @PreAuthorize("hasAuthority('ROLE_OWNER') or hasAuthority('OWNER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_ADMIN')")
    public void resetPassword(UUID userId, ResetPasswordRequest request, User currentUser) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditService.log(user.getStore().getId(), currentUser, "PASSWORD_RESET", "USER", userId,
                null, "Password reset by admin " + currentUser.getUsername());
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles(UUID storeId) {
        return roleRepository.findByStoreId(storeId).stream()
                .map(r -> RoleResponse.builder()
                        .id(r.getId())
                        .name(r.getName())
                        .description(r.getDescription())
                        .system(r.isSystemRole())
                        .permissions(r.getPermissions().stream()
                                .map(p -> p.getCode())
                                .collect(Collectors.toSet()))
                        .build())
                .collect(Collectors.toList());
    }

    private UserResponse toResponse(User user) {
        Set<String> perms = new HashSet<>();
        if (user.getRoles() != null) {
            for (Role r : user.getRoles()) {
                if (r.getPermissions() != null) {
                    for (Permission p : r.getPermissions()) {
                        perms.add(p.getCode());
                    }
                }
            }
        }

        return UserResponse.builder()
                .id(user.getId())
                .storeId(user.getStore() != null ? user.getStore().getId() : user.getStoreId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .active(user.isActive())
                .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .permissions(perms)
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
