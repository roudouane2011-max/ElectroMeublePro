package com.electrofurniture.retail.sales.repository;

import com.electrofurniture.retail.sales.entity.Sale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SaleRepository extends JpaRepository<Sale, UUID> {

    @Query(value = "SELECT nextval('sale_invoice_seq')", nativeQuery = true)
    Long getNextInvoiceSequence();

    @Query(value = "SELECT * FROM public.sales s WHERE s.store_id = :storeId AND s.deleted_at IS NULL " +
           "AND (:customerId IS NULL OR s.customer_id = :customerId) " +
           "AND (:status IS NULL OR s.status = :status::varchar) " +
           "AND (:search IS NULL OR LOWER(s.invoice_number::text) LIKE LOWER(('%' || :search || '%')))" +
           " ORDER BY s.sale_date DESC",
           countQuery = "SELECT COUNT(*) FROM public.sales s WHERE s.store_id = :storeId AND s.deleted_at IS NULL " +
           "AND (:customerId IS NULL OR s.customer_id = :customerId) " +
           "AND (:status IS NULL OR s.status = :status::varchar) " +
           "AND (:search IS NULL OR LOWER(s.invoice_number::text) LIKE LOWER(('%' || :search || '%')))",
           nativeQuery = true)
    Page<Sale> searchSales(@Param("storeId") UUID storeId,
                           @Param("customerId") UUID customerId,
                           @Param("status") String status,
                           @Param("search") String search,
                           Pageable pageable);

    @Query("SELECT s FROM Sale s WHERE s.id = :id AND s.store.id = :storeId AND s.deletedAt IS NULL")
    Optional<Sale> findByIdAndStoreId(@Param("id") UUID id, @Param("storeId") UUID storeId);

    Optional<Sale> findByIdempotencyKey(String idempotencyKey);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.store.id = :storeId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL " +
           "AND s.saleDate >= :start AND s.saleDate <= :end")
    long countConfirmedSalesBetween(@Param("storeId") UUID storeId,
                                   @Param("start") java.time.Instant start,
                                   @Param("end") java.time.Instant end);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.store.id = :storeId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL")
    long countAllConfirmedSales(@Param("storeId") UUID storeId);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.store.id = :storeId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL " +
           "AND s.saleDate >= :start AND s.saleDate <= :end")
    java.math.BigDecimal sumConfirmedSalesBetween(@Param("storeId") UUID storeId,
                                                 @Param("start") java.time.Instant start,
                                                 @Param("end") java.time.Instant end);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.store.id = :storeId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL")
    java.math.BigDecimal sumAllConfirmedSales(@Param("storeId") UUID storeId);

    @Query("SELECT s FROM Sale s WHERE s.store.id = :storeId AND " +
           "(s.updatedAt >= :since OR (s.deletedAt IS NOT NULL AND s.deletedAt >= :since)) " +
           "ORDER BY s.updatedAt ASC")
    Page<Sale> findChangesSince(@Param("storeId") UUID storeId,
                               @Param("since") java.time.Instant since,
                               Pageable pageable);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.seller.id = :sellerId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL")
    long countConfirmedSalesBySeller(@Param("sellerId") UUID sellerId);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.seller.id = :sellerId AND s.status = 'CONFIRMED' AND s.deletedAt IS NULL")
    java.math.BigDecimal sumConfirmedSalesBySeller(@Param("sellerId") UUID sellerId);
}
