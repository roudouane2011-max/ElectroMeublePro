package com.electrofurniture.retail.cash.service;

import com.electrofurniture.retail.cash.dto.CashDtos.*;
import com.electrofurniture.retail.cash.entity.CashRegister;
import com.electrofurniture.retail.cash.entity.CashTransaction;
import com.electrofurniture.retail.cash.repository.CashRegisterRepository;
import com.electrofurniture.retail.cash.repository.CashTransactionRepository;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CashRegisterService {

    private final CashRegisterRepository cashRegisterRepository;
    private final CashTransactionRepository cashTransactionRepository;
    private final StoreRepository storeRepository;

    @PreAuthorize("hasAuthority('CASH_MANAGE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public CashRegisterResponse openRegister(UUID storeId, OpenRegisterRequest request, User currentUser) {
        Optional<CashRegister> existing = cashRegisterRepository.findOpenRegister(storeId, currentUser.getId());
        if (existing.isPresent()) {
            return toResponse(existing.orElseThrow());
        }

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        CashRegister register = new CashRegister();
        register.setStore(store);
        register.setUser(currentUser);
        register.setOpenDate(LocalDate.now());
        register.setOpeningBalance(request.getOpeningBalance());
        register.setExpectedBalance(request.getOpeningBalance());
        register.setStatus("OPEN");
        register.setNotes(request.getNotes());
        register.setOpenedBy(currentUser);

        register = cashRegisterRepository.save(register);

        // Record opening transaction
        CashTransaction tx = new CashTransaction();
        tx.setRegister(register);
        tx.setTransactionType("OPENING");
        tx.setAmount(request.getOpeningBalance());
        tx.setReferenceType("REGISTER");
        tx.setReferenceId(register.getId());
        tx.setNotes("Opening balance");
        tx.setCreatedBy(currentUser);
        cashTransactionRepository.save(tx);

        log.info("Cash register opened: [{}] by {}", register.getId(), currentUser.getUsername());
        return toResponse(register);
    }

    @PreAuthorize("hasAuthority('CASH_MANAGE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional(readOnly = true)
    public CashRegisterResponse getCurrentRegister(UUID storeId, User currentUser) {
        CashRegister register = cashRegisterRepository.findOpenRegister(storeId, currentUser.getId())
                .or(() -> cashRegisterRepository.findFirstOpenRegisterByStore(storeId))
                .orElseThrow(() -> new BusinessException("NO_OPEN_REGISTER", "No open cash register found for this session"));
        return toResponse(register);
    }

    public Optional<CashRegister> findOpenRegisterForStore(UUID storeId, UUID userId) {
        return cashRegisterRepository.findOpenRegister(storeId, userId)
                .or(() -> cashRegisterRepository.findFirstOpenRegisterByStore(storeId));
    }

    @PreAuthorize("hasAuthority('CASH_MANAGE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public CashRegisterResponse closeRegister(UUID storeId, UUID registerId, CloseRegisterRequest request, User currentUser) {
        CashRegister register = cashRegisterRepository.findById(registerId)
                .filter(r -> r.getStore().getId().equals(storeId))
                .orElseThrow(() -> new ResourceNotFoundException("CashRegister", registerId));

        if (!"OPEN".equals(register.getStatus())) {
            throw new BusinessException("REGISTER_ALREADY_CLOSED", "Cash register is already closed");
        }

        register.setActualBalance(request.getActualBalance());
        register.setDifference(request.getActualBalance().subtract(register.getExpectedBalance()));
        register.setCloseDate(LocalDate.now());
        register.setStatus("CLOSED");
        register.setClosedBy(currentUser);
        if (request.getNotes() != null) {
            register.setNotes((register.getNotes() != null ? register.getNotes() + "\n" : "") + request.getNotes());
        }

        register = cashRegisterRepository.save(register);
        log.info("Cash register closed: [{}] difference: {}", register.getId(), register.getDifference());
        return toResponse(register);
    }

    @Transactional
    public void recordCashMovement(
            UUID registerId, String transactionType, BigDecimal amount,
            String referenceType, UUID referenceId, String notes, User currentUser) {

        CashRegister register = cashRegisterRepository.findById(registerId)
                .orElseThrow(() -> new ResourceNotFoundException("CashRegister", registerId));

        if (!"OPEN".equals(register.getStatus())) {
            throw new BusinessException("REGISTER_CLOSED", "Cannot record transaction on closed register");
        }

        // Adjust expected balance according to direction
        switch (transactionType) {
            case "SALE_CASH", "PAYMENT_IN", "DEPOSIT" ->
                register.setExpectedBalance(register.getExpectedBalance().add(amount.abs()));
            case "EXPENSE", "WITHDRAWAL" ->
                register.setExpectedBalance(register.getExpectedBalance().subtract(amount.abs()));
            case "ADJUSTMENT" ->
                register.setExpectedBalance(register.getExpectedBalance().add(amount));
            default -> {}
        }
        cashRegisterRepository.save(register);

        CashTransaction tx = new CashTransaction();
        tx.setRegister(register);
        tx.setTransactionType(transactionType);
        tx.setAmount(amount.abs());
        tx.setReferenceType(referenceType);
        tx.setReferenceId(referenceId);
        tx.setNotes(notes);
        tx.setCreatedBy(currentUser);
        cashTransactionRepository.save(tx);
    }

    @PreAuthorize("hasAuthority('CASH_MANAGE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional(readOnly = true)
    public Page<CashTransactionResponse> getRegisterTransactions(UUID registerId, Pageable pageable) {
        return cashTransactionRepository.findByRegisterId(registerId, pageable)
                .map(tx -> CashTransactionResponse.builder()
                        .id(tx.getId())
                        .registerId(tx.getRegisterId())
                        .transactionType(tx.getTransactionType())
                        .amount(tx.getAmount())
                        .referenceType(tx.getReferenceType())
                        .referenceId(tx.getReferenceId())
                        .notes(tx.getNotes())
                        .createdByUsername(tx.getCreatedByUsername())
                        .createdAt(tx.getCreatedAt())
                        .build());
    }

    public CashRegisterResponse toResponse(CashRegister register) {
        return CashRegisterResponse.builder()
                .id(register.getId())
                .storeId(register.getStoreId())
                .userId(register.getUserId())
                .username(register.getUsername())
                .openDate(register.getOpenDate())
                .closeDate(register.getCloseDate())
                .openingBalance(register.getOpeningBalance())
                .expectedBalance(register.getExpectedBalance())
                .actualBalance(register.getActualBalance())
                .difference(register.getDifference())
                .status(register.getStatus())
                .notes(register.getNotes())
                .openedByUsername(register.getOpenedByUsername())
                .closedByUsername(register.getClosedByUsername())
                .build();
    }
}
