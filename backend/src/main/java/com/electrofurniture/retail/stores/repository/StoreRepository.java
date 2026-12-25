package com.electrofurniture.retail.stores.repository;

import com.electrofurniture.retail.stores.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface StoreRepository extends JpaRepository<Store, UUID> {

    java.util.List<com.electrofurniture.retail.stores.entity.Store> findByOrganizationId(UUID organizationId);

    long countByOrganizationId(UUID organizationId);
}