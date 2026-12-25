package com.electrofurniture.desktop.core.api;

import com.electrofurniture.desktop.core.auth.UserSession;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);
    private static ApiClient instance;

    public static final String CONFIG_FILE_NAME = "server.conf";
    private String baseUrl = resolveInitialBaseUrl();
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private static String resolveInitialBaseUrl() {
        String prop = System.getProperty("api.base.url");
        if (prop != null && !prop.isBlank()) {
            return normalizeUrl(prop);
        }
        String conf = loadConfiguredServerUrl();
        if (conf != null && !conf.isBlank()) {
            return conf;
        }
        String env = System.getenv("API_BASE_URL");
        if (env != null && !env.isBlank()) {
            return normalizeUrl(env);
        }
        return "http://localhost:8085";
    }

    public static Path getServerConfigPath() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Paths.get(localAppData, "ElectroMeublePro", CONFIG_FILE_NAME);
        }
        return Paths.get(System.getProperty("user.home"), ".electromeuble", CONFIG_FILE_NAME);
    }

    public static String loadConfiguredServerUrl() {
        try {
            Path p = getServerConfigPath();
            if (Files.exists(p)) {
                String line = Files.readString(p, StandardCharsets.UTF_8).trim();
                if (!line.isBlank()) {
                    return normalizeUrl(line);
                }
            }
        } catch (Exception e) {
            log.warn("Could not read server.conf: {}", e.getMessage());
        }
        return null;
    }

    public static String normalizeUrl(String input) {
        if (input == null || input.isBlank()) return "http://localhost:8085";
        String s = input.trim();
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://" + s;
        }
        int schemeIdx = s.indexOf("://");
        String hostPart = schemeIdx >= 0 ? s.substring(schemeIdx + 3) : s;
        if (!hostPart.contains(":") && !hostPart.contains("/")) {
            s += ":8085";
        }
        if (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public synchronized void saveServerUrl(String newUrl) throws Exception {
        String normalized = normalizeUrl(newUrl);
        Path p = getServerConfigPath();
        if (p.getParent() != null) {
            Files.createDirectories(p.getParent());
        }
        Files.writeString(p, normalized, StandardCharsets.UTF_8);
        setBaseUrl(normalized);
        log.info("Server base URL configured and saved: {}", normalized);
    }

    private ApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) {
            instance = new ApiClient();
        }
        return instance;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null && baseUrl.endsWith("/")) {
            this.baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        } else {
            this.baseUrl = baseUrl;
        }
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    private HttpRequest.Builder createRequestBuilder(String path) {
        String fullUrl = baseUrl + (path.startsWith("/") ? path : "/" + path);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");

        UserSession session = UserSession.getInstance();
        if (session.isAuthenticated()) {
            builder.header("Authorization", "Bearer " + session.getAccessToken());
        }

        return builder;
    }

    // ── Synchronous Methods ─────────────────────────────────

    public <T> T get(String path, Class<T> responseType) throws Exception {
        HttpRequest req = createRequestBuilder(path).GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return handleResponse(res, responseType);
    }

    public <T> T get(String path, TypeReference<T> responseType) throws Exception {
        HttpRequest req = createRequestBuilder(path).GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return handleResponse(res, responseType);
    }

    public <T> T post(String path, Object body, Class<T> responseType) throws Exception {
        String json = body != null ? objectMapper.writeValueAsString(body) : "";
        HttpRequest req = createRequestBuilder(path)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return handleResponse(res, responseType);
    }

    public <T> T put(String path, Object body, Class<T> responseType) throws Exception {
        String json = body != null ? objectMapper.writeValueAsString(body) : "";
        HttpRequest req = createRequestBuilder(path)
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return handleResponse(res, responseType);
    }

    public <T> T patch(String path, Object body, Class<T> responseType) throws Exception {
        String json = body != null ? objectMapper.writeValueAsString(body) : "";
        HttpRequest req = createRequestBuilder(path)
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return handleResponse(res, responseType);
    }

    public void delete(String path) throws Exception {
        HttpRequest req = createRequestBuilder(path).DELETE().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            throw new ApiException(res.statusCode(), "API Error: " + res.body());
        }
    }

    // ── Asynchronous Methods ────────────────────────────────

    public CompletableFuture<JsonNode> getAsync(String path) {
        return getAsync(path, JsonNode.class);
    }

    public CompletableFuture<JsonNode> postAsync(String path, Object body) {
        return postAsync(path, body, JsonNode.class);
    }

    public CompletableFuture<JsonNode> putAsync(String path, Object body) {
        return putAsync(path, body, JsonNode.class);
    }

    public <T> CompletableFuture<T> getAsync(String path, Class<T> responseType) {
        HttpRequest req = createRequestBuilder(path).GET().build();
        return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    try {
                        return handleResponse(res, responseType);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    public <T> CompletableFuture<T> getAsync(String path, TypeReference<T> responseType) {
        HttpRequest req = createRequestBuilder(path).GET().build();
        return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    try {
                        return handleResponse(res, responseType);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    public <T> CompletableFuture<T> postAsync(String path, Object body, Class<T> responseType) {
        try {
            String json = body != null ? objectMapper.writeValueAsString(body) : "";
            HttpRequest req = createRequestBuilder(path)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenApply(res -> {
                        try {
                            return handleResponse(res, responseType);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<JsonNode> patchAsync(String path, Object body) {
        return patchAsync(path, body, JsonNode.class);
    }

    public <T> CompletableFuture<T> patchAsync(String path, Object body, Class<T> responseType) {
        try {
            String json = body != null ? objectMapper.writeValueAsString(body) : "";
            HttpRequest req = createRequestBuilder(path)
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenApply(res -> {
                        try {
                            return handleResponse(res, responseType);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<Void> deleteAsync(String path) {
        try {
            HttpRequest req = createRequestBuilder(path).DELETE().build();
            return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenApply(res -> {
                        try {
                            return handleResponse(res, Void.class);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public <T> CompletableFuture<T> putAsync(String path, Object body, Class<T> responseType) {
        try {
            String json = body != null ? objectMapper.writeValueAsString(body) : "";
            HttpRequest req = createRequestBuilder(path)
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenApply(res -> {
                        try {
                            return handleResponse(res, responseType);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> responseType) throws Exception {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            if (responseType == Void.class || response.body() == null || response.body().isBlank()) {
                return null;
            }
            if (responseType == String.class) {
                return responseType.cast(response.body());
            }
            return objectMapper.readValue(response.body(), responseType);
        } else {
            log.error("API error [{}]: {}", response.statusCode(), response.body());
            throw new ApiException(response.statusCode(), response.body());
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, TypeReference<T> responseType) throws Exception {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            if (response.body() == null || response.body().isBlank()) {
                return null;
            }
            return objectMapper.readValue(response.body(), responseType);
        } else {
            log.error("API error [{}]: {}", response.statusCode(), response.body());
            throw new ApiException(response.statusCode(), response.body());
        }
    }

    public static class ApiException extends RuntimeException {
        private final int statusCode;

        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
