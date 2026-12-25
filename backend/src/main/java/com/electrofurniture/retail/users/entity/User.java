package com.electrofurniture.retail.users.entity;

import com.electrofurniture.retail.stores.entity.Store;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(length = 50)
    private String phone;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "last_login")
    private Instant lastLogin;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    // ── UserDetails ────────────────────────────────────
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        for (Role role : roles) {
            String roleName = role.getName();
            if (roleName.startsWith("ROLE_")) {
                authorities.add(new SimpleGrantedAuthority(roleName));
                authorities.add(new SimpleGrantedAuthority(roleName.substring(5)));
            } else {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName));
                authorities.add(new SimpleGrantedAuthority(roleName));
            }
            if (role.getPermissions() != null) {
                for (Permission perm : role.getPermissions()) {
                    authorities.add(new SimpleGrantedAuthority(perm.getCode()));
                }
            }
        }
        return authorities;
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return deletedAt == null; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return active && deletedAt == null; }

    public boolean hasPermission(String permissionCode) {
        return getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals(permissionCode));
    }

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "active_store_id")
    private UUID activeStoreId;

    public UUID getStoreId() {
        if (storeId != null) return storeId;
        if (store != null) return store.getId();
        return activeStoreId;
    }

    /**
     * Returns the currently-active store for this user.
     * If activeStoreId is set (after branch switch), returns it.
     * Otherwise returns the user's home store.
     */
    public UUID getEffectiveStoreId() {
        if (activeStoreId != null) return activeStoreId;
        if (storeId != null) return storeId;
        return store != null ? store.getId() : null;
    }

    public boolean isOwnerRole() {
        if (roles == null) return false;
        return roles.stream().anyMatch(r -> {
            String n = r.getName().toUpperCase();
            return n.contains("OWNER") || n.contains("ADMIN") || n.contains("MANAGER");
        });
    }
}