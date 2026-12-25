package com.electrofurniture.retail.organizations.controller;

import com.electrofurniture.retail.organizations.dto.OrganizationDtos.*;
import com.electrofurniture.retail.organizations.service.OrganizationService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/organization")
@RequiredArgsConstructor
@Tag(name = "Organization & Branches", description = "Multi-branch management for a shop owner")
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping
    @Operation(summary = "Get current organization and its branches")
    public ResponseEntity<OrganizationResponse> getOrganization(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(organizationService.getOrganization(user));
    }

    @GetMapping("/branches")
    @Operation(summary = "List all branches in the organization")
    public ResponseEntity<List<BranchResponse>> listBranches(
            @AuthenticationPrincipal User user) {
        OrganizationResponse org = organizationService.getOrganization(user);
        return ResponseEntity.ok(org.getBranches());
    }

    @PostMapping("/branches")
    @Operation(summary = "Create a new branch (owner only)")
    public ResponseEntity<BranchResponse> createBranch(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateBranchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(organizationService.createBranch(user, request));
    }

    @PostMapping("/switch-store")
    @Operation(summary = "Switch the active store (returns new JWT is handled separately)")
    public ResponseEntity<Map<String, String>> switchStore(
            @AuthenticationPrincipal User user,
            @RequestBody SwitchStoreRequest request) {
        organizationService.switchStore(user, request.getStoreId());
        return ResponseEntity.ok(Map.of(
                "status", "OK",
                "message", "Active store switched. Login again to get a fresh token or refresh your session."
        ));
    }
}