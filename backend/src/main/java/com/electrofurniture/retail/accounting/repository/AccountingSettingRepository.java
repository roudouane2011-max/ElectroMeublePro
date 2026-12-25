package com.electrofurniture.retail.accounting.repository;

import com.electrofurniture.retail.accounting.domain.AccountingSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountingSettingRepository extends JpaRepository<AccountingSetting, Long> {
    Optional<AccountingSetting> findByKey(String key);
}
