package com.electrofurniture.desktop.core.licensing;

import com.electrofurniture.desktop.core.auth.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class LicenseGuard {

    private static final Logger log = LoggerFactory.getLogger(LicenseGuard.class);
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "license-guard");
        t.setDaemon(true);
        return t;
    });

    private static boolean started = false;
    private static final java.util.List<java.util.function.Consumer<LicenseState>> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void addListener(java.util.function.Consumer<LicenseState> listener) {
        if (listener != null) {
            LISTENERS.add(listener);
            listener.accept(LicenseState.get());
        }
    }

    public static void start() {
        if (started) {
            checkAsync();
            return;
        }
        started = true;
        new Thread(LicenseGuard::doCheck, "license-check-first").start();
        SCHEDULER.scheduleAtFixedRate(LicenseGuard::doCheck, 12, 12, TimeUnit.HOURS);
    }

    public static void checkAsync() {
        new Thread(LicenseGuard::doCheck, "license-check-manual").start();
    }

    public static void doCheck() {
        String installationId = InstallationIdStore.getOrCreate();
        String deviceId = DeviceFingerprint.generate();

        UserSession session = UserSession.getInstance();
        String storeName = session.getStoreName() != null && !session.getStoreName().isBlank()
                ? session.getStoreName() : "Unknown Store";
        String ownerName = session.getFullName() != null && !session.getFullName().isBlank()
                ? session.getFullName() : (session.getUsername() != null ? session.getUsername() : "Unknown Owner");

        log.info("License check: store={}, owner={}", storeName, ownerName);

        // 1. Register (creates/updates License with storeName)
        LicensingClient.RegisterResult reg = LicensingClient.register(
                installationId, deviceId, storeName, ownerName, "", ""
        );
        if (reg.success && reg.data != null) {
            updateState(LicenseState.get(), reg.data);
            log.info("Register OK. Mode={}, Plan={}, Days={}",
                    LicenseState.get().getMode(), LicenseState.get().getPlan(), LicenseState.get().getDaysRemaining());
            notifyListeners();
        } else {
            log.warn("Register failed: {}", reg.message);
        }
    }

    private static void notifyListeners() {
        LicenseState s = LicenseState.get();
        for (var l : LISTENERS) {
            try { l.accept(s); } catch (Exception ignored) {}
        }
    }

    private static void updateState(LicenseState state, JsonNode d) {
        boolean trialActive = d.path("trialActive").asBoolean(false);
        boolean expired = d.path("expired").asBoolean(false);
        String status = d.path("status").asText("");
        String plan = d.path("plan").asText("");
        long days = d.path("daysRemaining").asLong(0);
        String expiresAt = d.path("expiresAt").asText("");

        state.setPlan(plan);
        state.setStatus(status);
        state.setDaysRemaining(days);
        state.setExpiresAt(expiresAt);

        if ("REVOKED".equals(status) || "SUSPENDED".equals(status) || expired) {
            state.setMode(LicenseState.Mode.EXPIRED);
        } else if (trialActive) {
            state.setMode(LicenseState.Mode.TRIAL);
        } else if ("ACTIVE".equals(status)) {
            state.setMode(LicenseState.Mode.FULL);
        } else {
            state.setMode(LicenseState.Mode.UNKNOWN);
        }
    }
}