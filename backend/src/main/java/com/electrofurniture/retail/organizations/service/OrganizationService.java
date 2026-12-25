package com.electrofurniture.retail.organizations.service;

import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.organizations.dto.OrganizationDtos.*;
import com.electrofurniture.retail.organizations.entity.Organization;
import com.electrofurniture.retail.organizations.repository.OrganizationRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationService {

    private final OrganizationRepository orgRepository;
    private final StoreRepository storeRepository;
    private final UserRepository userRepository;

    /**
     * Get or create the organization for the current user.
     */
    @Transactional
    public Organization getOrCreateForUser(User user) {
        // 1) Direct link on user
        if (user.getOrganizationId() != null) {
            return orgRepository.findById(user.getOrganizationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Organization", user.getOrganizationId()));
        }

        // 2) Find by owner
        return orgRepository.findByOwnerUserId(user.getId()).orElseGet(() -> {
            // 3) Create new — auto-migration for legacy single-store users
            Organization org = new Organization();
            org.setName(user.getStore() != null ? user.getStore().getName() : "مؤسسة " + user.getUsername());
            org.setOwnerUserId(user.getId());
            org.setPhone(user.getPhone());
            org = orgRepository.save(org);

            // Link current user + their store
            user.setOrganizationId(org.getId());
            userRepository.save(user);

            if (user.getStore() != null) {
                Store s = user.getStore();
                s.setOrganizationId(org.getId());
                s.setMainBranch(true);
                if (s.getBranchCode() == null) s.setBranchCode("MAIN");
                storeRepository.save(s);
            }

            log.info("Auto-created organization '{}' for user {}", org.getName(), user.getUsername());
            return org;
        });
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getOrganization(User user) {
        Organization org = getOrCreateForUser(user);
        List<BranchResponse> branches = listBranches(org.getId());
        return OrganizationResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .ownerUserId(org.getOwnerUserId())
                .phone(org.getPhone())
                .email(org.getEmail())
                .branches(branches)
                .build();
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listBranches(UUID organizationId) {
        List<Store> stores = storeRepository.findByOrganizationId(organizationId);
        List<BranchResponse> result = new ArrayList<>();
        for (Store s : stores) {
            long userCount = userRepository.countByStoreIdAndDeletedAtIsNull(s.getId());
            result.add(BranchResponse.builder()
                    .id(s.getId())
                    .name(s.getName())
                    .phone(s.getPhone())
                    .address(s.getAddress())
                    .branchCode(s.getBranchCode())
                    .isMainBranch(s.isMainBranch())
                    .isActive(s.isActive())
                    .createdAt(s.getCreatedAt())
                    .userCount(userCount)
                    .build());
        }
        return result;
    }

    @Transactional
    public BranchResponse createBranch(User ownerUser, CreateBranchRequest req) {
        Organization org = getOrCreateForUser(ownerUser);

        // Only owner can create branches
        if (org.getOwnerUserId() != null && !org.getOwnerUserId().equals(ownerUser.getId())) {
            // Allow if user has OWNER role
            boolean isOwnerRole = ownerUser.getRoles().stream()
                    .anyMatch(r -> "OWNER".equalsIgnoreCase(r.getName()));
            if (!isOwnerRole) {
                throw new BusinessException("NOT_AUTHORIZED", "Only the organization owner can create branches");
            }
        }

        Store branch = new Store();
        branch.setName(req.getName());
        branch.setPhone(req.getPhone());
        branch.setAddress(req.getAddress());
        branch.setOrganizationId(org.getId());
        branch.setMainBranch(false);
        branch.setBranchCode(req.getBranchCode() != null ? req.getBranchCode() : generateBranchCode(org.getId()));
        branch.setActive(true);
        branch = storeRepository.save(branch);

        log.info("Branch created: {} [{}] under organization {}",
                branch.getName(), branch.getId(), org.getName());

        return BranchResponse.builder()
                .id(branch.getId())
                .name(branch.getName())
                .phone(branch.getPhone())
                .address(branch.getAddress())
                .branchCode(branch.getBranchCode())
                .isMainBranch(false)
                .isActive(true)
                .createdAt(branch.getCreatedAt())
                .userCount(0)
                .build();
    }

    /**
     * Switch the user's active store to a branch they're authorized for.
     */
    @Transactional
    public void switchStore(User user, UUID targetStoreId) {
        Organization org = getOrCreateForUser(user);

        Store target = storeRepository.findById(targetStoreId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", targetStoreId));

        if (!org.getId().equals(target.getOrganizationId())) {
            throw new BusinessException("NOT_AUTHORIZED", "You don't have access to this branch");
        }

        user.setActiveStoreId(targetStoreId);
        userRepository.save(user);

        log.info("User {} switched active store to {}", user.getUsername(), target.getName());
    }

    private String generateBranchCode(UUID orgId) {
        long count = storeRepository.countByOrganizationId(orgId);
        return "BR-" + String.format("%03d", count + 1);
    }
}