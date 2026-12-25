package com.electrofurniture.retail.licensing.client;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LicenseStateRepository extends JpaRepository<LicenseState, Long> {
}
