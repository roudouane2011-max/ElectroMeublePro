package com.electrofurniture.retail.backup.controller;

import com.electrofurniture.retail.backup.dto.BackupDtos.BackupInfoResponse;
import com.electrofurniture.retail.backup.dto.BackupDtos.BackupManifest;
import com.electrofurniture.retail.backup.service.BackupService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/backup")
@RequiredArgsConstructor
@Tag(name = "Backup & Maintenance", description = "Store catalog, customer, and settings backup export")
public class BackupController {

    private final BackupService backupService;

    @GetMapping("/info")
    @PreAuthorize("hasAuthority('BACKUP_MANAGE') or hasAuthority('ROLE_OWNER')")
    @Operation(summary = "Get backup status and store entity counts")
    public ResponseEntity<BackupInfoResponse> getBackupInfo(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(backupService.getBackupInfo(user.getStoreId()));
    }

    @PostMapping("/export")
    @PreAuthorize("hasAuthority('BACKUP_MANAGE') or hasAuthority('ROLE_OWNER')")
    @Operation(summary = "Export complete store data manifest for backup")
    public ResponseEntity<BackupManifest> exportBackup(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(backupService.exportBackup(user.getStoreId(), user));
    }
}
