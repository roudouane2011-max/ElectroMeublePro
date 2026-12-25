package com.electrofurniture.retail.deliveries.repository;

import com.electrofurniture.retail.deliveries.entity.Delivery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

    @Query("SELECT d FROM Delivery d WHERE d.sale.id = :saleId")
    List<Delivery> findBySaleId(@Param("saleId") UUID saleId);

    Optional<Delivery> findByDeliveryNumber(String deliveryNumber);

    @Query("SELECT d FROM Delivery d WHERE d.store.id = :storeId " +
           "AND (:status IS NULL OR d.status = :status) " +
           "AND (:scheduledDate IS NULL OR d.scheduledDate = :scheduledDate) " +
           "ORDER BY d.scheduledDate ASC, d.createdAt DESC")
    Page<Delivery> searchDeliveries(
            @Param("storeId") UUID storeId,
            @Param("status") String status,
            @Param("scheduledDate") LocalDate scheduledDate,
            Pageable pageable
    );
}
