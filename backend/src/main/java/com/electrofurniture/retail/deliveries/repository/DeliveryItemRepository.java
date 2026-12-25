package com.electrofurniture.retail.deliveries.repository;

import com.electrofurniture.retail.deliveries.entity.DeliveryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DeliveryItemRepository extends JpaRepository<DeliveryItem, UUID> {

    @Query("SELECT di FROM DeliveryItem di WHERE di.delivery.id = :deliveryId")
    List<DeliveryItem> findByDeliveryId(@Param("deliveryId") UUID deliveryId);
}
