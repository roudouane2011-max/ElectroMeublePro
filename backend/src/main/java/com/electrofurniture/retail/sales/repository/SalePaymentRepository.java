package com.electrofurniture.retail.sales.repository;

import com.electrofurniture.retail.sales.entity.SalePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SalePaymentRepository extends JpaRepository<SalePayment, UUID> {
    @Query("SELECT sp FROM SalePayment sp WHERE sp.sale.id = :saleId")
    List<SalePayment> findBySaleId(@Param("saleId") UUID saleId);
}
