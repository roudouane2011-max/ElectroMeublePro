package com.electrofurniture.retail.accounting.repository;

import com.electrofurniture.retail.accounting.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByAccountCode(String accountCode);
    List<Account> findByActiveTrueOrderByAccountCodeAsc();
    List<Account> findByAccountClassOrderByAccountCodeAsc(Integer accountClass);
}
