package com.electrofurniture.desktop.core.licensing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class LicensingClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static final String DEFAULT_ONLINE_URL = "https://api.elgoleadevl.com";
    public static final String DEFAULT_LOCAL_URL = "http://localhost:8080";

    public static String getServerUrl() {
        String prop = System.getProperty("licensing.server.url");
        if (prop != null && !prop.isBlank()) return prop.trim();
        String env = System.getenv("LICENSING_SERVER_URL");
        if (env != null && !env.isBlank()) return env.trim();
        return getConfig().getProperty("licensing.server.url", DEFAULT_ONLINE_URL);
    }

    public static String getProductCode() {
        return getConfig().getProperty("licensing.product.code", "ELECTRO_MEUBLE_PRO");
    }

    // ==================== CUSTOMER REGISTRATION ====================
    public static RegisterResult registerCustomerAccount(String shopName, String ownerName, String phone, String password,
                                                         String installationId, String deviceId) {
        String primaryUrl = getServerUrl();
        RegisterResult res = doCustomerRegister(primaryUrl, shopName, ownerName, phone, password, installationId, deviceId);
        if (!res.success && !primaryUrl.contains("localhost:8080") && !primaryUrl.contains("127.0.0.1:8080")) {
            // Attempt local fallback
            RegisterResult localRes = doCustomerRegister(DEFAULT_LOCAL_URL, shopName, ownerName, phone, password, installationId, deviceId);
            if (localRes.success) return localRes;
        }
        return res;
    }

    private static RegisterResult doCustomerRegister(String baseUrl, String shopName, String ownerName, String phone,
                                                    String password, String installationId, String deviceId) {
        try {
            URL url = new URL(baseUrl + "/api/v1/registration/register");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("ngrok-skip-browser-warning", "true");
            conn.setRequestProperty("User-Agent", "ElectroMeublePro/1.0");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            Map<String, String> body = new HashMap<>();
            body.put("shopName", shopName != null ? shopName : "");
            body.put("ownerName", ownerName != null ? ownerName : "");
            body.put("phone", phone != null ? phone : "");
            body.put("email", "");
            body.put("password", password != null ? password : "password123");
            body.put("productCode", getProductCode());
            body.put("installationId", installationId);
            body.put("deviceId", deviceId);
            body.put("appVersion", "1.0.0");
            body.put("osVersion", System.getProperty("os.name", "") + " " + System.getProperty("os.version", ""));

            String json = MAPPER.writeValueAsString(body);
            try (OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (code >= 200 && code < 300) {
                JsonNode root = MAPPER.readTree(resp);
                JsonNode data = root.has("data") ? root.get("data") : root;
                return new RegisterResult(true, "OK", data);
            }
            return new RegisterResult(false, "Registration failed (" + code + "): " + resp, null);
        } catch (Exception e) {
            return new RegisterResult(false, "Cannot reach " + baseUrl + ": " + e.getMessage(), null);
        }
    }

    // ==================== REGISTER ====================
    public static class RegisterResult {
        public final boolean success;
        public final String message;
        public final JsonNode data;
        public RegisterResult(boolean success, String message, JsonNode data) {
            this.success = success; this.message = message; this.data = data;
        }
    }

    public static RegisterResult register(String installationId, String deviceId,
                                          String storeName, String ownerName,
                                          String phone, String address) {
        String primaryUrl = getServerUrl();
        RegisterResult res = doRegister(primaryUrl, installationId, deviceId, storeName, ownerName, phone, address);
        if (!res.success && !primaryUrl.contains("localhost:8080") && !primaryUrl.contains("127.0.0.1:8080")) {
            RegisterResult localRes = doRegister(DEFAULT_LOCAL_URL, installationId, deviceId, storeName, ownerName, phone, address);
            if (localRes.success) return localRes;
        }
        return res;
    }

    private static RegisterResult doRegister(String baseUrl, String installationId, String deviceId,
                                             String storeName, String ownerName,
                                             String phone, String address) {
        try {
            URL url = new URL(baseUrl + "/api/v1/licensing/client/register");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("ngrok-skip-browser-warning", "true");
            conn.setRequestProperty("User-Agent", "ElectroMeublePro/1.0");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            Map<String, String> body = new HashMap<>();
            body.put("installationId", installationId);
            body.put("deviceId", deviceId);
            body.put("storeName", storeName != null ? storeName : "");
            body.put("ownerName", ownerName != null ? ownerName : "");
            body.put("phone", phone != null ? phone : "");
            body.put("address", address != null ? address : "");
            body.put("email", "");
            body.put("appVersion", "1.0.0");
            body.put("osVersion", System.getProperty("os.name", "") + " " + System.getProperty("os.version", ""));
            body.put("productCode", getProductCode());

            String json = MAPPER.writeValueAsString(body);
            try (OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (code >= 200 && code < 300) {
                JsonNode root = MAPPER.readTree(resp);
                JsonNode data = root.has("data") ? root.get("data") : root;
                return new RegisterResult(true, "OK", data);
            }
            return new RegisterResult(false, "Register failed (" + code + "): " + resp, null);
        } catch (Exception e) {
            return new RegisterResult(false, "Cannot reach " + baseUrl + ": " + e.getMessage(), null);
        }
    }

    // ==================== HANDSHAKE ====================
    public static class HandshakeResult {
        public final boolean success;
        public final String message;
        public final JsonNode data;
        public HandshakeResult(boolean success, String message, JsonNode data) {
            this.success = success; this.message = message; this.data = data;
        }
    }

    public static HandshakeResult handshake(String installationId, String deviceId) {
        String primaryUrl = getServerUrl();
        HandshakeResult res = doHandshake(primaryUrl, installationId, deviceId);
        if (!res.success && !primaryUrl.contains("localhost:8080") && !primaryUrl.contains("127.0.0.1:8080")) {
            HandshakeResult localRes = doHandshake(DEFAULT_LOCAL_URL, installationId, deviceId);
            if (localRes.success) return localRes;
        }
        return res;
    }

    private static HandshakeResult doHandshake(String baseUrl, String installationId, String deviceId) {
        try {
            URL url = new URL(baseUrl + "/api/v1/licensing/handshake");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("ngrok-skip-browser-warning", "true");
            conn.setRequestProperty("User-Agent", "ElectroMeublePro/1.0");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            Map<String, String> body = new HashMap<>();
            body.put("installationId", installationId);
            body.put("hardwareGuid", deviceId);
            body.put("deviceName", System.getenv("COMPUTERNAME") != null ? System.getenv("COMPUTERNAME") : "PC");
            body.put("appVersion", "1.0.0");
            body.put("osVersion", System.getProperty("os.name", "") + " " + System.getProperty("os.version", ""));
            body.put("clientTimestamp", java.time.Instant.now().toString());

            String json = MAPPER.writeValueAsString(body);
            try (OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (code >= 200 && code < 300) {
                JsonNode root = MAPPER.readTree(resp);
                JsonNode data = root.has("data") ? root.get("data") : root;
                return new HandshakeResult(true, "OK", data);
            }
            return new HandshakeResult(false, "Handshake failed (" + code + "): " + resp, null);
        } catch (Exception e) {
            return new HandshakeResult(false, "Cannot reach " + baseUrl + ": " + e.getMessage(), null);
        }
    }

    // ==================== STATUS ====================
    public static class StatusResult {
        public final boolean success;
        public final String message;
        public final JsonNode data;
        public StatusResult(boolean success, String message, JsonNode data) {
            this.success = success; this.message = message; this.data = data;
        }
    }

    public static StatusResult status(String installationId) {
        String primaryUrl = getServerUrl();
        StatusResult res = doStatus(primaryUrl, installationId);
        if (!res.success && !primaryUrl.contains("localhost:8080") && !primaryUrl.contains("127.0.0.1:8080")) {
            StatusResult localRes = doStatus(DEFAULT_LOCAL_URL, installationId);
            if (localRes.success) return localRes;
        }
        return res;
    }

    private static StatusResult doStatus(String baseUrl, String installationId) {
        try {
            URL url = new URL(baseUrl + "/api/v1/licensing/client/status?installationId=" + installationId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("ngrok-skip-browser-warning", "true");
            conn.setRequestProperty("User-Agent", "ElectroMeublePro/1.0");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (code >= 200 && code < 300) {
                JsonNode root = MAPPER.readTree(resp);
                JsonNode data = root.has("data") ? root.get("data") : root;
                return new StatusResult(true, "OK", data);
            }
            return new StatusResult(false, "Status failed (" + code + ")", null);
        } catch (Exception e) {
            return new StatusResult(false, "Cannot reach " + baseUrl + ": " + e.getMessage(), null);
        }
    }

    private static Properties getConfig() {
        Properties props = new Properties();
        try {
            Path cfg = Paths.get(System.getenv("APPDATA"), "ElectroMeublePro", "config.properties");
            if (Files.exists(cfg)) {
                try (InputStream in = Files.newInputStream(cfg)) { props.load(in); }
            }
        } catch (Exception ignored) {}
        return props;
    }

    // ==================== ACTIVATE (manual key entry) ====================
    public static class ActivateResult {
        public final boolean success;
        public final String message;
        public final JsonNode data;
        public ActivateResult(boolean success, String message, JsonNode data) {
            this.success = success; this.message = message; this.data = data;
        }
    }

    public static ActivateResult activate(String licenseKey, String installationId, String deviceId) {
        String primaryUrl = getServerUrl();
        ActivateResult res = doActivate(primaryUrl, licenseKey, installationId, deviceId);
        if (!res.success && !primaryUrl.contains("localhost:8080") && !primaryUrl.contains("127.0.0.1:8080")) {
            ActivateResult localRes = doActivate(DEFAULT_LOCAL_URL, licenseKey, installationId, deviceId);
            if (localRes.success) return localRes;
        }
        return res;
    }

    private static ActivateResult doActivate(String baseUrl, String licenseKey, String installationId, String deviceId) {
        try {
            URL url = new URL(baseUrl + "/api/v1/licensing/activate");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("ngrok-skip-browser-warning", "true");
            conn.setRequestProperty("User-Agent", "ElectroMeublePro/1.0");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            Map<String, String> body = new HashMap<>();
            body.put("licenseKey", licenseKey.trim().toUpperCase());
            body.put("installationId", installationId);
            body.put("deviceId", deviceId);
            body.put("appVersion", "1.0.0");
            body.put("osVersion", System.getProperty("os.name", "") + " " + System.getProperty("os.version", ""));

            String json = MAPPER.writeValueAsString(body);
            try (OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (code >= 200 && code < 300) {
                JsonNode root = MAPPER.readTree(resp);
                JsonNode data = root.has("data") ? root.get("data") : root;
                return new ActivateResult(true, "OK", data);
            }
            String msg = "Activation failed (" + code + ")";
            try {
                JsonNode root = MAPPER.readTree(resp);
                String d = root.path("message").asText(root.path("error").asText(""));
                if (!d.isBlank()) msg = d;
            } catch (Exception ignored) {}
            return new ActivateResult(false, msg, null);
        } catch (Exception e) {
            return new ActivateResult(false, "Cannot reach " + baseUrl + ": " + e.getMessage(), null);
        }
    }
}