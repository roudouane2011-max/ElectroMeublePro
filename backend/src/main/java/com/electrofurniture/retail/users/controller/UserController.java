package com.electrofurniture.retail.users.controller;

import com.electrofurniture.retail.users.dto.UserDtos.*;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Users & Roles", description = "User management and RBAC access control")
public class UserController {

    private final UserService userService;

    @GetMapping("/users")
    @Operation(summary = "List users for the store")
    public ResponseEntity<Page<UserResponse>> listUsers(
            @AuthenticationPrincipal User user,
            @PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(userService.listUsers(user.getStore().getId(), pageable));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user details by ID")
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/users/{id}/activity-summary")
    @Operation(summary = "Get user activity summary and statistics")
    public ResponseEntity<UserActivitySummary> getUserActivitySummary(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserActivitySummary(id));
    }

    @PostMapping("/users")
    @Operation(summary = "Create a new user")
    public ResponseEntity<UserResponse> createUser(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(user.getStore().getId(), request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/users/{id}")
    @Operation(summary = "Update an existing user")
    public ResponseEntity<UserResponse> updateUser(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request, user));
    }

    @PatchMapping("/users/{id}/toggle-status")
    @Operation(summary = "Toggle user active status")
    public ResponseEntity<UserResponse> toggleUserStatus(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(userService.toggleUserStatus(id, user));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Soft delete a user")
    public ResponseEntity<Void> deleteUser(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        userService.deleteUser(id, user);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/users/{id}/password")
    @Operation(summary = "Change user password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request, user);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/users/{id}/reset-password")
    @Operation(summary = "Reset user password by admin")
    public ResponseEntity<Void> resetPassword(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request, user);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/roles")
    @Operation(summary = "List all available roles and permissions")
    public ResponseEntity<List<RoleResponse>> listRoles(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.listRoles(user.getStore().getId()));
    }
}
