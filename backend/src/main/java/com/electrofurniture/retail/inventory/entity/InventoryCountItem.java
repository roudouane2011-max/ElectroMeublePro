package com.electrofurniture.retail.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "inventory_count_items")
@Getter @Setter @NoArgsConstructor
public class InventoryCountItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "count_id", nullable = false)
    @JsonIgnore
    private InventoryCount count;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "expected_qty", nullable = false)
    private int expectedQty;

    @Column(name = "counted_qty")
    private Integer countedQty;

    @Column(name = "difference")
    private Integer difference;

    @Column(columnDefinition = "TEXT")
    private String notes;
}