package com.electrofurniture.retail.returns.repository;

import com.electrofurniture.retail.returns.entity.SaleReturn;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SaleReturnRepository extends JpaRepository<SaleReturn, UUID> {

    Page<SaleReturn> findByStoreIdOrderByReturnDateDesc(UUID storeId, Pageable pageable);

    Page<SaleReturn> findBySaleIdOrderByReturnDateDesc(UUID saleId, Pageable pageable);

    long countByStoreId(UUID storeId);

    @Query(value = "SELECT nextval('sale_return_seq')", nativeQuery = true)
    Long getNextReturnSequence();
}