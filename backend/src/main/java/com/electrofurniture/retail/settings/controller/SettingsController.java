package com.electrofurniture.retail.settings.controller;

import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import com.electrofurniture.retail.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.electrofurniture.retail.settings.service.SettingsService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
@Tag(name = "System Settings", description = "Store-wide configuration, VAT, invoice prefix, policies")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping
    @Operation(summary = "Get current system and store configuration settings")
    public ResponseEntity<SystemSettings> getSettings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(settingsService.getSettings(user.getStoreId()));
    }

    @PutMapping
    @Operation(summary = "Update store configuration settings")
    public ResponseEntity<SystemSettings> updateSettings(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateSettings(user.getStoreId(), request, user));
    }
}
