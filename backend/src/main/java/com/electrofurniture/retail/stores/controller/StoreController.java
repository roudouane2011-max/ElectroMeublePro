package com.electrofurniture.retail.stores.controller;

import com.electrofurniture.retail.stores.dto.StoreDtos.StoreResponse;
import com.electrofurniture.retail.stores.dto.StoreDtos.UpdateStoreRequest;
import com.electrofurniture.retail.stores.service.StoreService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/store")
@RequiredArgsConstructor
@Tag(name = "Store Profile", description = "Current store profile and settings")
public class StoreController {

    private final StoreService storeService;

    @GetMapping("/me")
    @Operation(summary = "Get current store details")
    public ResponseEntity<StoreResponse> getCurrentStore(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(storeService.getStore(user.getStoreId()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current store details and settings")
    public ResponseEntity<StoreResponse> updateCurrentStore(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateStoreRequest request) {
        return ResponseEntity.ok(storeService.updateStore(user.getStoreId(), request, user));
    }
}
