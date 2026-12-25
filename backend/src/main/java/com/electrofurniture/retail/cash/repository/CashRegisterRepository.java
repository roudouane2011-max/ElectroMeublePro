package com.electrofurniture.retail.cash.repository;

import com.electrofurniture.retail.cash.entity.CashRegister;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CashRegisterRepository extends JpaRepository<CashRegister, UUID> {

    @Query("SELECT r FROM CashRegister r WHERE r.store.id = :storeId AND r.status = 'OPEN' AND (:userId IS NULL OR r.user.id = :userId)")
    Optional<CashRegister> findOpenRegister(@Param("storeId") UUID storeId, @Param("userId") UUID userId);

    @Query("SELECT r FROM CashRegister r WHERE r.store.id = :storeId AND r.status = 'OPEN'")
    Optional<CashRegister> findFirstOpenRegisterByStore(@Param("storeId") UUID storeId);
}
