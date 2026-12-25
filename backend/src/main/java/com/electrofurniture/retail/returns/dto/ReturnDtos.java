package com.electrofurniture.retail.returns.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ReturnDtos {

    @Data
    public static class CreateReturnRequest {
        @NotNull
        private UUID saleId;
        @NotNull
        private UUID warehouseId;
        @NotEmpty
        @Valid
        private List<ReturnItemRequest> items;
        private String reason;
        private String refundMethod;
    }

    @Data
    public static class ReturnItemRequest {
        @NotNull
        private UUID saleItemId;
        @Min(1)
        private int quantity;
        private String condition = "GOOD";
    }

    @Data @Builder
    public static class ReturnResponse {
        private UUID id;
        private String returnNumber;
        private UUID saleId;
        private String saleInvoiceNumber;
        private UUID customerId;
        private String customerName;
        private String status;
        private String condition;
        private BigDecimal refundAmount;
        private String refundMethod;
        private String reason;
        private Instant returnDate;
        private List<ReturnItemResponse> items;
    }

    @Data @Builder
    public static class ReturnItemResponse {
        private UUID id;
        private UUID saleItemId;
        private UUID productId;
        private String productSku;
        private String productNameAr;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private String condition;
    }
}