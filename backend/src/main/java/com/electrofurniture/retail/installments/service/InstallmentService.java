package com.electrofurniture.retail.installments.service;

import com.electrofurniture.retail.cash.entity.CashRegister;
import com.electrofurniture.retail.cash.service.CashRegisterService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.service.CustomerService;
import com.electrofurniture.retail.installments.dto.InstallmentDtos.*;
import com.electrofurniture.retail.installments.entity.Installment;
import com.electrofurniture.retail.installments.entity.InstallmentPayment;
import com.electrofurniture.retail.installments.entity.InstallmentPlan;
import com.electrofurniture.retail.installments.repository.InstallmentPaymentRepository;
import com.electrofurniture.retail.installments.repository.InstallmentPlanRepository;
import com.electrofurniture.retail.installments.repository.InstallmentRepository;
import com.electrofurniture.retail.sales.dto.SaleDtos.InstallmentPlanRequest;
import com.electrofurniture.retail.sales.entity.Sale;
import com.electrofurniture.retail.users.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InstallmentService {

    private final InstallmentPlanRepository planRepository;
    private final InstallmentRepository installmentRepository;
    private final InstallmentPaymentRepository paymentRepository;
    private final CustomerService customerService;
    private final CashRegisterService cashRegisterService;
    private final com.electrofurniture.retail.accounting.service.CentralizedPostingEngine postingEngine;

    @Transactional
    public InstallmentPlan createPlanForSale(Sale sale, Customer customer, InstallmentPlanRequest request, User currentUser) {
        BigDecimal totalAmount = sale.getGrandTotal();
        BigDecimal downPayment = request.getDownPayment() != null ? request.getDownPayment() : BigDecimal.ZERO;
        BigDecimal remainingAmount = totalAmount.subtract(downPayment);

        if (remainingAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("INVALID_INSTALLMENT", "Down payment covers total amount; installment plan not needed");
        }

        int numInstallments = request.getNumInstallments();
        if (numInstallments < 1) {
            throw new BusinessException("INVALID_INSTALLMENT", "Number of installments must be at least 1");
        }

        // Equal distribution with HALF_UP rounding
        BigDecimal baseInstallment = remainingAmount.divide(BigDecimal.valueOf(numInstallments), 2, RoundingMode.HALF_UP);
        BigDecimal sumBase = baseInstallment.multiply(BigDecimal.valueOf(numInstallments));
        BigDecimal adjustment = remainingAmount.subtract(sumBase);

        InstallmentPlan plan = new InstallmentPlan();
        plan.setSale(sale);
        plan.setCustomer(customer);
        plan.setTotalAmount(totalAmount);
        plan.setDownPayment(downPayment);
        plan.setRemainingAmount(remainingAmount);
        plan.setNumInstallments(numInstallments);
        plan.setFrequency(request.getFrequency() != null ? request.getFrequency() : "MONTHLY");
        LocalDate firstDue = request.getFirstDueDate() != null ? request.getFirstDueDate() : LocalDate.now().plusMonths(1);
        plan.setFirstDueDate(firstDue);
        plan.setInstallmentAmount(baseInstallment);
        plan.setLastInstallmentAdjustment(adjustment);
        plan.setStatus("ACTIVE");
        plan.setCreatedBy(currentUser);

        plan = planRepository.save(plan);

        // Generate schedule
        for (int i = 1; i <= numInstallments; i++) {
            Installment item = new Installment();
            item.setPlan(plan);
            item.setInstallmentNumber(i);

            // Last installment gets the adjustment so total matches to the cent
            BigDecimal due = (i == numInstallments) ? baseInstallment.add(adjustment) : baseInstallment;
            item.setAmountDue(due);
            item.setAmountPaid(BigDecimal.ZERO);

            LocalDate dueDate = calculateDueDate(firstDue, plan.getFrequency(), i - 1);
            item.setDueDate(dueDate);
            item.setStatus("DUE");

            plan.getInstallments().add(installmentRepository.save(item));
        }

        log.info("Installment plan created for sale {} (customer: {}) with {} installments",
                sale.getInvoiceNumber(), customer.getName(), numInstallments);
        return plan;
    }

    private LocalDate calculateDueDate(LocalDate startDate, String frequency, int index) {
        if (index == 0) return startDate;
        return switch (frequency.toUpperCase()) {
            case "WEEKLY" -> startDate.plusWeeks(index);
            case "BIWEEKLY" -> startDate.plusWeeks(index * 2L);
            default -> startDate.plusMonths(index);
        };
    }

    @PreAuthorize("hasAuthority('SALE_CREATE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public InstallmentPlanResponse recordPayment(UUID installmentId, RecordInstallmentPaymentRequest request, User currentUser) {
        Installment installment = installmentRepository.findById(installmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Installment", installmentId));

        InstallmentPlan plan = installment.getPlan();
        if (!"ACTIVE".equals(plan.getStatus())) {
            throw new BusinessException("PLAN_NOT_ACTIVE", "Installment plan is not active");
        }

        BigDecimal payAmount = request.getAmount();
        BigDecimal newPaid = installment.getAmountPaid().add(payAmount);
        installment.setAmountPaid(newPaid);

        if (newPaid.compareTo(installment.getAmountDue()) >= 0) {
            installment.setStatus("PAID");
            installment.setPaidDate(Instant.now());
        } else {
            installment.setStatus("PARTIAL");
        }
        installmentRepository.save(installment);

        // Record payment record
        InstallmentPayment payment = new InstallmentPayment();
        payment.setInstallment(installment);
        payment.setPlan(plan);
        payment.setAmount(payAmount);
        payment.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CASH");
        payment.setReference(request.getReference());
        payment.setCreatedBy(currentUser);
        paymentRepository.save(payment);

        // Update customer debt balance (decrease debt)
        customerService.updateBalanceAndRecordTransaction(
                plan.getCustomer().getId(),
                "INSTALLMENT_PAYMENT",
                payAmount.negate(),
                "INST-" + plan.getInvoiceNumber() + "-" + installment.getInstallmentNumber(),
                installment.getId(),
                "دفعة قسط رقم " + installment.getInstallmentNumber(),
                currentUser
        );

        // If paid in cash, record in active cash register
        if ("CASH".equalsIgnoreCase(payment.getPaymentMethod())) {
            Optional<CashRegister> openRegister = cashRegisterService.findOpenRegisterForStore(
                    plan.getSale().getStoreId(), currentUser.getId());
            openRegister.ifPresent(reg -> cashRegisterService.recordCashMovement(
                    reg.getId(), "PAYMENT_IN", payAmount, "INSTALLMENT",
                    installment.getId(), "Installment payment #" + installment.getInstallmentNumber(), currentUser
            ));
        }

        // Post to SCF Accounting
        try {
            postingEngine.postInstallmentPayment(
                    payment.getId(),
                    "PAY-" + installment.getInstallmentNumber(),
                    plan.getInvoiceNumber() != null ? plan.getInvoiceNumber() : "CONTRACT",
                    LocalDate.now(),
                    plan.getSale() != null ? plan.getSale().getStoreId() : null,
                    plan.getCustomer().getId(),
                    plan.getCustomer().getName(),
                    payAmount,
                    payment.getPaymentMethod(),
                    currentUser != null ? currentUser.getId() : null
            );
        } catch (Exception ex) {
            log.warn("Could not post installment payment to SCF accounting: {}", ex.getMessage());
        }

        // Check if all installments in plan are paid
        boolean allPaid = plan.getInstallments().stream().allMatch(i -> "PAID".equals(i.getStatus()));
        if (allPaid) {
            plan.setStatus("COMPLETED");
            planRepository.save(plan);
        }

        return toPlanResponse(plan);
    }

    @PreAuthorize("hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public InstallmentPlanResponse getPlan(UUID planId) {
        InstallmentPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("InstallmentPlan", planId));
        return toPlanResponse(plan);
    }

    @PreAuthorize("hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public Optional<InstallmentPlanResponse> getPlanBySaleId(UUID saleId) {
        return planRepository.findBySaleId(saleId).map(this::toPlanResponse);
    }

    @PreAuthorize("hasAuthority('SALE_VIEW')")
    @Transactional(readOnly = true)
    public Page<InstallmentResponse> getOverdueInstallments(UUID storeId, Pageable pageable) {
        return installmentRepository.findOverdueInstallments(storeId, LocalDate.now(), pageable)
                .map(this::toInstallmentResponse);
    }

    public InstallmentPlanResponse toPlanResponse(InstallmentPlan plan) {
        return InstallmentPlanResponse.builder()
                .id(plan.getId())
                .saleId(plan.getSaleId())
                .invoiceNumber(plan.getInvoiceNumber())
                .customerId(plan.getCustomerId())
                .customerName(plan.getCustomerName())
                .totalAmount(plan.getTotalAmount())
                .downPayment(plan.getDownPayment())
                .remainingAmount(plan.getRemainingAmount())
                .numInstallments(plan.getNumInstallments())
                .frequency(plan.getFrequency())
                .firstDueDate(plan.getFirstDueDate())
                .installmentAmount(plan.getInstallmentAmount())
                .lastInstallmentAdjustment(plan.getLastInstallmentAdjustment())
                .status(plan.getStatus())
                .createdAt(plan.getCreatedAt())
                .installments(plan.getInstallments().stream().map(this::toInstallmentResponse).toList())
                .build();
    }

    public InstallmentResponse toInstallmentResponse(Installment i) {
        return InstallmentResponse.builder()
                .id(i.getId())
                .planId(i.getPlanId())
                .installmentNumber(i.getInstallmentNumber())
                .amountDue(i.getAmountDue())
                .amountPaid(i.getAmountPaid())
                .dueDate(i.getDueDate())
                .paidDate(i.getPaidDate())
                .status(i.getStatus())
                .build();
    }
}
