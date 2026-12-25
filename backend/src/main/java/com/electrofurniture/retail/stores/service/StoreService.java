package com.electrofurniture.retail.stores.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.stores.dto.StoreDtos.StoreResponse;
import com.electrofurniture.retail.stores.dto.StoreDtos.UpdateStoreRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public StoreResponse getStore(UUID storeId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));
        return toResponse(store);
    }

    @Transactional
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE') or hasAuthority('ROLE_OWNER')")
    public StoreResponse updateStore(UUID storeId, UpdateStoreRequest request, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        String oldName = store.getName();
        store.setName(request.getName());
        store.setAddress(request.getAddress());
        store.setPhone(request.getPhone());
        store.setTaxId(request.getTaxId());
        store.setLogoUrl(request.getLogoUrl());
        if (request.getSettings() != null) {
            store.setSettings(request.getSettings());
        }

        Store saved = storeRepository.save(store);

        auditService.log(storeId, currentUser, "STORE_UPDATED", "STORE", storeId,
                oldName, saved.getName());

        return toResponse(saved);
    }

    private StoreResponse toResponse(Store store) {
        return StoreResponse.builder()
                .id(store.getId())
                .name(store.getName())
                .address(store.getAddress())
                .phone(store.getPhone())
                .taxId(store.getTaxId())
                .logoUrl(store.getLogoUrl())
                .settings(store.getSettings())
                .createdAt(store.getCreatedAt())
                .build();
    }
}
