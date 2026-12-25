package com.electrofurniture.retail.users.repository;

import com.electrofurniture.retail.users.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    @Query("SELECT r FROM Role r WHERE r.store.id = :storeId")
    List<Role> findByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT r FROM Role r WHERE r.name = :name AND r.store.id = :storeId")
    Optional<Role> findByNameAndStoreId(@Param("name") String name, @Param("storeId") UUID storeId);
}