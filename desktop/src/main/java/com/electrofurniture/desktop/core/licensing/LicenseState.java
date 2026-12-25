package com.electrofurniture.desktop.core.licensing;

public class LicenseState {

    private static LicenseState INSTANCE;

    public enum Mode { UNKNOWN, TRIAL, FULL, EXPIRED, OFFLINE_GRACE }

    private Mode mode = Mode.UNKNOWN;
    private long daysRemaining = 0;
    private String plan = "";
    private String status = "";
    private String expiresAt = "";
    private long lastCheckMillis = 0;

    public static synchronized LicenseState get() {
        if (INSTANCE == null) INSTANCE = new LicenseState();
        return INSTANCE;
    }

    public Mode getMode() { return mode; }
    public void setMode(Mode m) { this.mode = m; }

    public long getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(long d) { this.daysRemaining = d; }

    public String getPlan() { return plan; }
    public void setPlan(String p) { this.plan = p; }

    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }

    public String getExpiresAt() { return expiresAt; }
    public void setExpiresAt(String e) { this.expiresAt = e; }

    public long getLastCheckMillis() { return lastCheckMillis; }
    public void setLastCheckMillis(long t) { this.lastCheckMillis = t; }

    public boolean isFullAccess() {
        return mode == Mode.FULL || mode == Mode.TRIAL || mode == Mode.OFFLINE_GRACE;
    }

    public boolean isPosOnly() {
        return mode == Mode.EXPIRED;
    }
}