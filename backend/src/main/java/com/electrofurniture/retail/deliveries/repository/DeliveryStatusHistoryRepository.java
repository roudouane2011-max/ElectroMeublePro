package com.electrofurniture.retail.deliveries.repository;

import com.electrofurniture.retail.deliveries.entity.DeliveryStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DeliveryStatusHistoryRepository extends JpaRepository<DeliveryStatusHistory, UUID> {

    @Query("SELECT h FROM DeliveryStatusHistory h WHERE h.delivery.id = :deliveryId ORDER BY h.changedAt ASC")
    List<DeliveryStatusHistory> findByDeliveryId(@Param("deliveryId") UUID deliveryId);
}
