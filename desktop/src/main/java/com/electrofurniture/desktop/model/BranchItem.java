package com.electrofurniture.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class BranchItem {
    private UUID id;
    private String name;
    private String phone;
    private String address;
    private String branchCode;

    @JsonProperty("isMainBranch")
    private boolean mainBranch;

    @JsonProperty("isActive")
    private boolean active;

    private Instant createdAt;
    private long userCount;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public boolean isMainBranch() { return mainBranch; }
    public void setMainBranch(boolean mainBranch) { this.mainBranch = mainBranch; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public long getUserCount() { return userCount; }
    public void setUserCount(long userCount) { this.userCount = userCount; }

    public String getDisplayName() {
        return (mainBranch ? "⭐ " : "🏬 ") + (name != null ? name : "فرع");
    }

    @Override
    public String toString() { return getDisplayName(); }
}