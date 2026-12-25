package com.electrofurniture.retail.sales.repository;

import com.electrofurniture.retail.sales.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, UUID> {
    @Query("SELECT si FROM SaleItem si WHERE si.sale.id = :saleId")
    List<SaleItem> findBySaleId(@Param("saleId") UUID saleId);

    @Query("SELECT COALESCE(SUM(si.quantity * si.purchaseCostSnapshot), 0) FROM SaleItem si " +
           "WHERE si.sale.store.id = :storeId AND si.sale.status = 'CONFIRMED' AND si.sale.deletedAt IS NULL " +
           "AND si.sale.saleDate >= :start AND si.sale.saleDate <= :end")
    java.math.BigDecimal sumCostOfGoodsSoldBetween(@Param("storeId") UUID storeId,
                                                   @Param("start") java.time.Instant start,
                                                   @Param("end") java.time.Instant end);

    @Query("SELECT COALESCE(SUM(si.quantity * si.purchaseCostSnapshot), 0) FROM SaleItem si " +
           "WHERE si.sale.store.id = :storeId AND si.sale.status = 'CONFIRMED' AND si.sale.deletedAt IS NULL")
    java.math.BigDecimal sumAllCostOfGoodsSold(@Param("storeId") UUID storeId);

    @Query("SELECT p.id, p.sku, p.nameAr, p.nameFr, " +
           "COALESCE(c.nameAr, ''), " +
           "SUM(si.quantity), SUM(si.lineTotal), SUM(si.quantity * si.purchaseCostSnapshot) " +
           "FROM SaleItem si JOIN si.product p LEFT JOIN p.category c " +
           "WHERE si.sale.store.id = :storeId AND si.sale.status = 'CONFIRMED' AND si.sale.deletedAt IS NULL " +
           "AND si.sale.saleDate >= :start AND si.sale.saleDate <= :end " +
           "GROUP BY p.id, p.sku, p.nameAr, p.nameFr, c.nameAr " +
           "ORDER BY SUM(si.lineTotal) DESC")
    List<Object[]> findTopSellingProductsBetween(@Param("storeId") UUID storeId,
                                                 @Param("start") java.time.Instant start,
                                                 @Param("end") java.time.Instant end,
                                                 org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p.id, p.sku, p.nameAr, p.nameFr, " +
           "COALESCE(c.nameAr, ''), " +
           "SUM(si.quantity), SUM(si.lineTotal), SUM(si.quantity * si.purchaseCostSnapshot) " +
           "FROM SaleItem si JOIN si.product p LEFT JOIN p.category c " +
           "WHERE si.sale.store.id = :storeId AND si.sale.status = 'CONFIRMED' AND si.sale.deletedAt IS NULL " +
           "GROUP BY p.id, p.sku, p.nameAr, p.nameFr, c.nameAr " +
           "ORDER BY SUM(si.lineTotal) DESC")
    List<Object[]> findAllTopSellingProducts(@Param("storeId") UUID storeId,
                                            org.springframework.data.domain.Pageable pageable);
}
