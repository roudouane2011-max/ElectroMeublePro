package com.electrofurniture.retail.auth;

import com.electrofurniture.retail.auth.AuthDtos.*;
import com.electrofurniture.retail.common.config.AppProperties;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ConflictException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.Role;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.RoleRepository;
import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StoreRepository storeRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final com.electrofurniture.retail.users.repository.PermissionRepository permissionRepository;

    @Transactional
    public TokenResponse login(LoginRequest request) {
        UUID storeId = null;
        String rawStoreId = request.getStoreId();
        if (rawStoreId != null && !rawStoreId.isBlank() && !"00000000-0000-0000-0000-000000000001".equals(rawStoreId.trim())) {
            try {
                storeId = UUID.fromString(rawStoreId.trim());
            } catch (IllegalArgumentException ignored) {}
        }

        // If storeId is null or does not exist, resolve automatically
        if (storeId == null || !storeRepository.existsById(storeId)) {
            var users = userRepository.findByUsernameAndDeletedAtIsNull(request.getUsername());
            if (!users.isEmpty() && users.get(0).getStore() != null) {
                storeId = users.get(0).getStore().getId();
            } else {
                var firstStore = storeRepository.findAll().stream().findFirst();
                if (firstStore.isPresent()) {
                    storeId = firstStore.get().getId();
                } else {
                    throw new BusinessException("INVALID_STORE", "No store configured in system");
                }
            }
        }

        // Authenticate via Spring Security (username format: storeId:username)
        authManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                storeId + ":" + request.getUsername(),
                request.getPassword()
            )
        );

        User user = userRepository.findByUsernameAndStoreIdAndDeletedAtIsNull(request.getUsername(), storeId)
            .orElseThrow(() -> new ResourceNotFoundException("User", request.getUsername()));

        // Update last login
        user.setLastLogin(Instant.now());

        // Generate tokens
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), storeId);
        String refreshTokenValue = jwtService.generateRefreshToken(user.getId());

        // Store refresh token hash
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(refreshTokenValue));
        refreshToken.setExpiresAt(
            Instant.now().plusMillis(appProperties.getJwt().getRefreshTokenExpiryMs())
        );
        refreshTokenRepository.save(refreshToken);

        return buildTokenResponse(user, accessToken, refreshTokenValue, storeId);
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        // 1. Get primary store or create if none exists
        Store store = storeRepository.findAll().stream().findFirst().orElse(null);
        if (store == null) {
            store = new Store();
            store.setName(request.getStoreName() != null && !request.getStoreName().isBlank() ? request.getStoreName() : "إلكترو أثاث برُو");
            store.setPhone(request.getPhone());
            store = storeRepository.save(store);
        }

        // 2. Check if username already exists in this store
        if (userRepository.existsByStoreIdAndUsernameAndDeletedAtIsNull(store.getId(), request.getUsername())) {
            throw new ConflictException("اسم المستخدم مسجل مسبقاً في هذا المتجر: " + request.getUsername());
        }

        // 3. Find or create default admin role (OWNER has all permissions)
        final Store finalStore = store;
        Role role = roleRepository.findByNameAndStoreId("OWNER", store.getId())
            .or(() -> roleRepository.findByNameAndStoreId("ROLE_OWNER", finalStore.getId()))
            .or(() -> roleRepository.findByNameAndStoreId("MANAGER", finalStore.getId()))
            .orElseGet(() -> {
                Role r = new Role();
                r.setStore(finalStore);
                r.setName("OWNER");
                r.setDescription("مالك ومسؤول المتجر");
                return roleRepository.save(r);
            });

        if (role.getPermissions() == null || role.getPermissions().isEmpty()) {
            role.setPermissions(new java.util.HashSet<>(permissionRepository.findAll()));
            role = roleRepository.save(role);
        }

        // 4. Create and save user
        User user = new User();
        user.setStore(store);
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setActive(true);
        user.setRoles(Set.of(role));
        user = userRepository.save(user);

        log.info("Registered new user '{}' for store '{}'", user.getUsername(), store.getName());

        // 5. Generate tokens
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), store.getId());
        String refreshTokenValue = jwtService.generateRefreshToken(user.getId());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(refreshTokenValue));
        refreshToken.setExpiresAt(Instant.now().plusMillis(appProperties.getJwt().getRefreshTokenExpiryMs()));
        refreshTokenRepository.save(refreshToken);

        return buildTokenResponse(user, accessToken, refreshTokenValue, store.getId());
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        String tokenHash = hashToken(request.getRefreshToken());

        RefreshToken stored = refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash)
            .orElseThrow(() -> new BusinessException("INVALID_REFRESH_TOKEN", "Invalid or expired refresh token"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            stored.setRevokedAt(Instant.now());
            throw new BusinessException("REFRESH_TOKEN_EXPIRED", "Refresh token has expired");
        }

        User user = stored.getUser();
        UUID storeId = user.getEffectiveStoreId();

        // Revoke old refresh token
        stored.setRevoked(true);
        stored.setRevokedAt(Instant.now());

        // Generate new tokens
        String newAccess = jwtService.generateAccessToken(user.getId(), user.getUsername(), storeId);
        String newRefreshValue = jwtService.generateRefreshToken(user.getId());

        RefreshToken newRefresh = new RefreshToken();
        newRefresh.setUser(user);
        newRefresh.setTokenHash(hashToken(newRefreshValue));
        newRefresh.setExpiresAt(
            Instant.now().plusMillis(appProperties.getJwt().getRefreshTokenExpiryMs())
        );
        refreshTokenRepository.save(newRefresh);

        return buildTokenResponse(user, newAccess, newRefreshValue, storeId);
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        String tokenHash = hashToken(refreshTokenValue);
        refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash).ifPresent(t -> {
            t.setRevoked(true);
            t.setRevokedAt(Instant.now());
        });
    }

    @Transactional
    public void logoutAll(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId, Instant.now());
    }

    @Scheduled(cron = "0 0 2 * * *") // 2 AM daily
    @Transactional
    public void cleanupExpiredTokens() {
        refreshTokenRepository.deleteExpiredBefore(Instant.now().minusSeconds(86400));
        log.info("Cleaned up expired refresh tokens");
    }

    @Transactional(readOnly = true)
    public TokenResponse.UserInfo getCurrentUserInfo(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return buildUserInfo(user, user.getEffectiveStoreId());
    }

    public TokenResponse.UserInfo buildUserInfo(User user, UUID storeId) {
        TokenResponse.UserInfo userInfo = new TokenResponse.UserInfo();
        userInfo.setId(user.getId().toString());
        userInfo.setUsername(user.getUsername());
        userInfo.setFullName(user.getFullName());
        userInfo.setPhone(user.getPhone());
        UUID effectiveStoreId = storeId != null ? storeId : user.getStoreId();
        userInfo.setStoreId(effectiveStoreId != null ? effectiveStoreId.toString() : "");
        if (effectiveStoreId != null) {
            storeRepository.findById(effectiveStoreId).ifPresent(s -> userInfo.setStoreName(s.getName()));
        }

        java.util.Set<String> roles = new java.util.HashSet<>();
        java.util.Set<String> permissions = new java.util.HashSet<>();
        if (user.getRoles() != null) {
            for (com.electrofurniture.retail.users.entity.Role r : user.getRoles()) {
                roles.add(r.getName());
                if (r.getPermissions() != null) {
                    for (com.electrofurniture.retail.users.entity.Permission p : r.getPermissions()) {
                        permissions.add(p.getCode());
                    }
                }
            }
        }
        userInfo.setRoles(roles);
        userInfo.setPermissions(permissions);

        boolean isOwner = roles.contains("OWNER") || user.isOwnerRole();
        java.util.Map<String, Boolean> modules = new java.util.HashMap<>();
        modules.put("home", true);
        modules.put("sales", isOwner || permissions.contains("SALE_VIEW") || permissions.contains("SALE_CREATE"));
        modules.put("products", isOwner || permissions.contains("PRODUCT_VIEW"));
        modules.put("customers", isOwner || permissions.contains("CUSTOMER_VIEW"));
        modules.put("inventory", isOwner || permissions.contains("STOCK_VIEW"));
        modules.put("installments", isOwner || permissions.contains("CREDIT_VIEW"));
        modules.put("cash", isOwner || permissions.contains("CASH_VIEW"));
        modules.put("reports", isOwner || permissions.contains("REPORT_VIEW"));
        modules.put("approvals", isOwner || permissions.contains("CREDIT_APPROVE") || permissions.contains("DISCOUNT_APPROVE"));
        modules.put("devices", isOwner || permissions.contains("DEVICE_MANAGE"));
        modules.put("profitKpi", isOwner || permissions.contains("REPORT_PROFIT"));
        userInfo.setEnabledModules(modules);

        return userInfo;
    }

    private TokenResponse buildTokenResponse(User user, String accessToken, String refreshToken, UUID storeId) {
        TokenResponse.UserInfo userInfo = buildUserInfo(user, storeId);

        TokenResponse response = new TokenResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setExpiresIn(appProperties.getJwt().getAccessTokenExpiryMs() / 1000);
        response.setUser(userInfo);
        return response;
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    /**
     * Re-issue tokens reflecting the user's currently-active store.
     * Called after a successful branch switch.
     */
    @Transactional
    public AuthDtos.TokenResponse refreshBranchToken(User user) {
        User fresh = userRepository.findById(user.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        UUID effectiveStoreId = fresh.getEffectiveStoreId();
        if (effectiveStoreId == null) {
            throw new RuntimeException("User has no active store");
        }

        String accessToken = jwtService.generateAccessToken(
                fresh.getId(), fresh.getUsername(), effectiveStoreId);
        String refreshToken = jwtService.generateRefreshToken(fresh.getId());

        return buildTokenResponse(fresh, accessToken, refreshToken, effectiveStoreId);
    }
}