package com.electrofurniture.retail.stores.controller;

import com.electrofurniture.retail.stores.service.SetupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/setup")
@RequiredArgsConstructor
@Tag(name = "Setup", description = "First-time store initialization")
public class SetupController {

    private final SetupService setupService;

    @GetMapping("/status")
    @Operation(summary = "Check if store is initialized")
    public ResponseEntity<SetupStatusResponse> status() {
        boolean initialized = setupService.isInitialized();
        String storeId = null;
        String storeName = null;
        if (initialized) {
            var storeOpt = setupService.getPrimaryStore();
            if (storeOpt.isPresent()) {
                storeId = storeOpt.get().getId().toString();
                storeName = storeOpt.get().getName();
            }
        }
        return ResponseEntity.ok(new SetupStatusResponse(initialized, storeId, storeName));
    }

    @PostMapping("/initialize")
    @Operation(summary = "Initialize store with first admin user")
    public ResponseEntity<SetupResultResponse> initialize(@Valid @RequestBody SetupRequest request) {
        SetupService.SetupResult result = setupService.initialize(request);
        return ResponseEntity.ok(new SetupResultResponse(
            result.storeId().toString(),
            result.adminUserId().toString(),
            "Store initialized successfully. Please login."
        ));
    }

    // ── DTOs ────────────────────────────────────────────
    public record SetupStatusResponse(boolean initialized, String storeId, String storeName) {}

    public record SetupResultResponse(String storeId, String adminUserId, String message) {}

    @Data
    public static class SetupRequest {
        @NotBlank(message = "Store name is required")
        private String storeName;

        private String storePhone;
        private String storeAddress;

        @NotBlank(message = "Admin username is required")
        private String adminUsername;

        @NotBlank(message = "Admin password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String adminPassword;

        @NotBlank(message = "Admin full name is required")
        private String adminFullName;
    }
}
