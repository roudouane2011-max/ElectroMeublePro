package com.electrofurniture.retail.reports.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data @Builder
public class DailySalesPoint {
    private LocalDate date;
    private long count;
    private BigDecimal total;
}