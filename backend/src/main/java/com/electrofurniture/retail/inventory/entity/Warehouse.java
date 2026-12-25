package com.electrofurniture.retail.inventory.entity;

import com.electrofurniture.retail.stores.entity.Store;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "warehouses")
@Getter @Setter @NoArgsConstructor
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Store store;

    @Column(name = "store_id", insertable = false, updatable = false)
    private UUID storeId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "location_type", nullable = false, length = 50)
    private String locationType = "MAIN_STORE";

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();
}
