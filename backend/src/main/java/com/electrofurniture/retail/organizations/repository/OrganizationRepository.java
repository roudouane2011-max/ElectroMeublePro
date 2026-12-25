package com.electrofurniture.retail.organizations.repository;

import com.electrofurniture.retail.organizations.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
    Optional<Organization> findByOwnerUserId(UUID ownerUserId);
}