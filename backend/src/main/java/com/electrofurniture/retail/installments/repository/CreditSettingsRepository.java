package com.electrofurniture.retail.installments.repository;

import com.electrofurniture.retail.installments.entity.CreditSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CreditSettingsRepository extends JpaRepository<CreditSettings, UUID> {
}
