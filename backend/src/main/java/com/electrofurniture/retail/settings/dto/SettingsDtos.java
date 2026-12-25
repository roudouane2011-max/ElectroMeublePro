package com.electrofurniture.retail.settings.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public class SettingsDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SystemSettings {
        @Builder.Default
        private String currency = "DZD";

        @Builder.Default
        private String currencySymbol = "د.ج";

        @Builder.Default
        private String invoicePrefix = "INV-";

        @Builder.Default
        private String receiptHeader = "مرحباً بكم في إلكترو أثاث برُو";

        @Builder.Default
        private String receiptFooter = "شكراً لثقتكم - البضاعة المباعة تستبدل خلال 14 يوماً";

        @Builder.Default
        private BigDecimal defaultVatRate = new BigDecimal("19.00");

        @Builder.Default
        private Boolean allowNegativeStock = false;

        @Builder.Default
        private Integer returnWindowDays = 14;

        @Builder.Default
        private Integer defaultWarrantyMonths = 12;

        @Builder.Default
        private BigDecimal installmentInterestRate = BigDecimal.ZERO;

        @Builder.Default
        private Integer lowStockAlertThreshold = 5;

        @Builder.Default
        private Integer offlineSyncIntervalMinutes = 15;

        @Builder.Default
        private Boolean autoBackupEnabled = true;

        @Builder.Default
        private BigDecimal rate3m = new BigDecimal("5.00");

        @Builder.Default
        private BigDecimal rate6m = new BigDecimal("8.00");

        @Builder.Default
        private BigDecimal rate12m = new BigDecimal("15.00");

        @Builder.Default
        private BigDecimal rate24m = new BigDecimal("25.00");

        @Builder.Default
        private String installmentCalculationRule = "PROGRESSIVE";

        @Builder.Default
        private BigDecimal minDownPaymentPercent = new BigDecimal("20.00");

        @Builder.Default
        private Integer reminderDaysBeforeDue = 3;

        private String ccpAccountNumber;
        private String ccpKey;
        private String ccpAccountHolder;
        private String ccpRip;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateSettingsRequest {
        private String currency;
        private String currencySymbol;
        private String invoicePrefix;
        private String receiptHeader;
        private String receiptFooter;
        private BigDecimal defaultVatRate;
        private Boolean allowNegativeStock;
        private Integer returnWindowDays;
        private Integer defaultWarrantyMonths;
        private BigDecimal installmentInterestRate;
        private Integer lowStockAlertThreshold;
        private Integer offlineSyncIntervalMinutes;
        private Boolean autoBackupEnabled;

        private BigDecimal rate3m;
        private BigDecimal rate6m;
        private BigDecimal rate12m;
        private BigDecimal rate24m;
        private String installmentCalculationRule;
        private BigDecimal minDownPaymentPercent;
        private Integer reminderDaysBeforeDue;

        private String ccpAccountNumber;
        private String ccpKey;
        private String ccpAccountHolder;
        private String ccpRip;
    }
}
