package com.electrofurniture.retail.products.repository;

import com.electrofurniture.retail.products.entity.ProductSerialNumber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductSerialNumberRepository extends JpaRepository<ProductSerialNumber, UUID> {

    Optional<ProductSerialNumber> findBySerialNumber(String serialNumber);

    boolean existsBySerialNumber(String serialNumber);

    List<ProductSerialNumber> findByProductId(UUID productId);

    List<ProductSerialNumber> findByProductIdAndSerialStatus(UUID productId, String serialStatus);

    long countByProductIdAndSerialStatus(UUID productId, String serialStatus);

    @Query("SELECT s FROM ProductSerialNumber s JOIN FETCH s.product p WHERE s.serialNumber = :serialNumber AND p.store.id = :storeId")
    Optional<ProductSerialNumber> findBySerialNumberAndStoreId(@Param("serialNumber") String serialNumber, @Param("storeId") UUID storeId);

    List<ProductSerialNumber> findByPurchaseItemId(UUID purchaseItemId);
}
