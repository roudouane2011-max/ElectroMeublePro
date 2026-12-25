package com.electrofurniture.desktop.core.auth;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public class UserSession {

    private static UserSession instance;

    private UUID storeId;
    private String storeName;
    private UUID userId;
    private String username;
    private String fullName;
    private String accessToken;
    private String refreshToken;
    private Set<String> roles = Collections.emptySet();
    private Set<String> permissions = Collections.emptySet();

    private UserSession() {}

    public static synchronized UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }

    public boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public void clear() {
        storeId = null;
        storeName = null;
        userId = null;
        username = null;
        fullName = null;
        accessToken = null;
        roles = Collections.emptySet();
        permissions = Collections.emptySet();
    }

    public boolean hasPermission(String perm) {
        if (roles.contains("ROLE_OWNER") || roles.contains("OWNER") 
                || roles.contains("ROLE_ADMIN") || roles.contains("ADMIN")
                || roles.contains("ROLE_MANAGER") || roles.contains("MANAGER")
                || permissions.contains("ALL")) {
            return true;
        }
        return permissions.contains(perm);
    }

    public UUID getStoreId() { return storeId; }
    public void setStoreId(UUID storeId) { this.storeId = storeId; }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAccessToken() { return accessToken; }
    public String getToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles != null ? roles : Collections.emptySet(); }

    public Set<String> getPermissions() { return permissions; }
    public void setPermissions(Set<String> permissions) { this.permissions = permissions != null ? permissions : Collections.emptySet(); }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    /**
     * Update both tokens after a branch switch or token refresh.
     */
    public void updateTokens(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        if (refreshToken != null) {
            this.refreshToken = refreshToken;
        }
        // Optionally persist to disk if you have CredentialsStore
        // CredentialsStore.saveTokens(accessToken, refreshToken);
    }
}