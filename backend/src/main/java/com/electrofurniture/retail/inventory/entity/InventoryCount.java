package com.electrofurniture.retail.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "inventory_counts")
@Getter @Setter @NoArgsConstructor
public class InventoryCount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "warehouse_id", nullable = false)
    private UUID warehouseId;

    @Column(name = "count_number", nullable = false, unique = true, length = 50)
    private String countNumber;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "started_by")
    private UUID startedBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_by")
    private UUID completedBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "total_items", nullable = false)
    private int totalItems = 0;

    @Column(name = "items_with_difference", nullable = false)
    private int itemsWithDifference = 0;

    @Column(name = "total_shortage_qty", nullable = false)
    private int totalShortageQty = 0;

    @Column(name = "total_surplus_qty", nullable = false)
    private int totalSurplusQty = 0;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "count", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<InventoryCountItem> items = new ArrayList<>();
}