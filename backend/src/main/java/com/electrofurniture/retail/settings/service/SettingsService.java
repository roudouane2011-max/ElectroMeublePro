package com.electrofurniture.retail.settings.service;

import com.electrofurniture.retail.audit.service.AuditService;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.settings.dto.SettingsDtos.SystemSettings;
import com.electrofurniture.retail.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SettingsService {

    private final StoreRepository storeRepository;
    private final com.electrofurniture.retail.installments.repository.CreditSettingsRepository creditSettingsRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('SETTINGS_VIEW') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    public SystemSettings getSettings(UUID storeId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        SystemSettings settings = extractSettings(store.getSettings());

        // Merge from credit_settings table if present
        creditSettingsRepository.findById(storeId).ifPresent(cs -> {
            if (cs.getRate3m() != null) settings.setRate3m(cs.getRate3m());
            if (cs.getRate6m() != null) settings.setRate6m(cs.getRate6m());
            if (cs.getRate12m() != null) settings.setRate12m(cs.getRate12m());
            if (cs.getRate24m() != null) settings.setRate24m(cs.getRate24m());
            if (cs.getCalculationRule() != null) settings.setInstallmentCalculationRule(cs.getCalculationRule());
            if (cs.getMinDownPaymentPct() != null) settings.setMinDownPaymentPercent(cs.getMinDownPaymentPct());
            settings.setReminderDaysBeforeDue(cs.getReminderDaysBeforeDue());
            if (cs.getCcpAccountNumber() != null) settings.setCcpAccountNumber(cs.getCcpAccountNumber());
            if (cs.getCcpKey() != null) settings.setCcpKey(cs.getCcpKey());
            if (cs.getCcpAccountHolder() != null) settings.setCcpAccountHolder(cs.getCcpAccountHolder());
            if (cs.getCcpRip() != null) settings.setCcpRip(cs.getCcpRip());
        });

        return settings;
    }

    @Transactional
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE') or hasAuthority('ROLE_OWNER')")
    public SystemSettings updateSettings(UUID storeId, UpdateSettingsRequest request, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        SystemSettings current = getSettings(storeId);
        String oldCurrency = current.getCurrency();

        if (request.getCurrency() != null) current.setCurrency(request.getCurrency());
        if (request.getCurrencySymbol() != null) current.setCurrencySymbol(request.getCurrencySymbol());
        if (request.getInvoicePrefix() != null) current.setInvoicePrefix(request.getInvoicePrefix());
        if (request.getReceiptHeader() != null) current.setReceiptHeader(request.getReceiptHeader());
        if (request.getReceiptFooter() != null) current.setReceiptFooter(request.getReceiptFooter());
        if (request.getDefaultVatRate() != null) current.setDefaultVatRate(request.getDefaultVatRate());
        if (request.getAllowNegativeStock() != null) current.setAllowNegativeStock(request.getAllowNegativeStock());
        if (request.getReturnWindowDays() != null) current.setReturnWindowDays(request.getReturnWindowDays());
        if (request.getDefaultWarrantyMonths() != null) current.setDefaultWarrantyMonths(request.getDefaultWarrantyMonths());
        if (request.getInstallmentInterestRate() != null) current.setInstallmentInterestRate(request.getInstallmentInterestRate());
        if (request.getLowStockAlertThreshold() != null) current.setLowStockAlertThreshold(request.getLowStockAlertThreshold());
        if (request.getOfflineSyncIntervalMinutes() != null) current.setOfflineSyncIntervalMinutes(request.getOfflineSyncIntervalMinutes());
        if (request.getAutoBackupEnabled() != null) current.setAutoBackupEnabled(request.getAutoBackupEnabled());

        if (request.getRate3m() != null) current.setRate3m(request.getRate3m());
        if (request.getRate6m() != null) current.setRate6m(request.getRate6m());
        if (request.getRate12m() != null) current.setRate12m(request.getRate12m());
        if (request.getRate24m() != null) current.setRate24m(request.getRate24m());
        if (request.getInstallmentCalculationRule() != null) current.setInstallmentCalculationRule(request.getInstallmentCalculationRule());
        if (request.getMinDownPaymentPercent() != null) current.setMinDownPaymentPercent(request.getMinDownPaymentPercent());
        if (request.getReminderDaysBeforeDue() != null) current.setReminderDaysBeforeDue(request.getReminderDaysBeforeDue());

        if (request.getCcpAccountNumber() != null) current.setCcpAccountNumber(request.getCcpAccountNumber());
        if (request.getCcpKey() != null) current.setCcpKey(request.getCcpKey());
        if (request.getCcpAccountHolder() != null) current.setCcpAccountHolder(request.getCcpAccountHolder());
        if (request.getCcpRip() != null) current.setCcpRip(request.getCcpRip());

        // Sync with credit_settings table
        creditSettingsRepository.findById(storeId).ifPresent(cs -> {
            if (current.getRate3m() != null) cs.setRate3m(current.getRate3m());
            if (current.getRate6m() != null) cs.setRate6m(current.getRate6m());
            if (current.getRate12m() != null) cs.setRate12m(current.getRate12m());
            if (current.getRate24m() != null) cs.setRate24m(current.getRate24m());
            if (current.getInstallmentCalculationRule() != null) cs.setCalculationRule(current.getInstallmentCalculationRule());
            if (current.getMinDownPaymentPercent() != null) cs.setMinDownPaymentPct(current.getMinDownPaymentPercent());
            if (current.getReminderDaysBeforeDue() != null) cs.setReminderDaysBeforeDue(current.getReminderDaysBeforeDue());
            if (current.getCcpAccountNumber() != null) cs.setCcpAccountNumber(current.getCcpAccountNumber());
            if (current.getCcpKey() != null) cs.setCcpKey(current.getCcpKey());
            if (current.getCcpAccountHolder() != null) cs.setCcpAccountHolder(current.getCcpAccountHolder());
            if (current.getCcpRip() != null) cs.setCcpRip(current.getCcpRip());
            creditSettingsRepository.save(cs);
        });

        Map<String, Object> updatedMap = objectMapper.convertValue(current, new TypeReference<Map<String, Object>>() {});
        store.setSettings(updatedMap);
        storeRepository.save(store);

        auditService.log(storeId, currentUser, "SETTINGS_UPDATED", "SYSTEM_SETTINGS", storeId,
                oldCurrency, current.getCurrency() + " (VAT=" + current.getDefaultVatRate() + "%)");

        log.info("System settings updated for store {}", storeId);
        return current;
    }

    private SystemSettings extractSettings(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            return SystemSettings.builder().build();
        }
        try {
            return objectMapper.convertValue(map, SystemSettings.class);
        } catch (Exception e) {
            log.warn("Could not deserialize settings map, using defaults: {}", e.getMessage());
            return SystemSettings.builder().build();
        }
    }
}
