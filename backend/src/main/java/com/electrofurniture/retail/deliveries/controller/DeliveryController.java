package com.electrofurniture.retail.deliveries.controller;

import com.electrofurniture.retail.deliveries.dto.DeliveryDtos.*;
import com.electrofurniture.retail.deliveries.service.DeliveryService;
import com.electrofurniture.retail.users.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
@Tag(name = "Deliveries & Logistics", description = "Appliance & furniture home delivery dispatch, driver tracking and proof of delivery")
public class DeliveryController {

    private final DeliveryService deliveryService;

    @GetMapping
    @Operation(summary = "Search deliveries with pagination and filters")
    public ResponseEntity<Page<DeliveryResponse>> searchDeliveries(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledDate,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(deliveryService.searchDeliveries(
                user.getStoreId(), status, scheduledDate, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get delivery details by ID")
    public ResponseEntity<DeliveryResponse> getDelivery(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {

        return ResponseEntity.ok(deliveryService.getDelivery(user.getStoreId(), id));
    }

    @PostMapping
    @Operation(summary = "Create delivery order for a confirmed sale")
    public ResponseEntity<DeliveryResponse> createDelivery(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateDeliveryRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(deliveryService.createDelivery(user.getStoreId(), request, user));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update delivery status and driver/vehicle assignment")
    public ResponseEntity<DeliveryResponse> updateStatus(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDeliveryStatusRequest request) {

        return ResponseEntity.ok(deliveryService.updateStatus(user.getStoreId(), id, request, user));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Complete delivery with proof of delivery (photo & signature)")
    public ResponseEntity<DeliveryResponse> completeDelivery(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @RequestBody CompleteDeliveryRequest request) {

        return ResponseEntity.ok(deliveryService.completeDelivery(user.getStoreId(), id, request, user));
    }
}
