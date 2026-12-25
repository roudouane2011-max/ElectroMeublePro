package com.electrofurniture.retail.installments.service;

import com.electrofurniture.retail.cash.entity.CashRegister;
import com.electrofurniture.retail.cash.service.CashRegisterService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.common.exception.ResourceNotFoundException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.customers.service.CustomerDocumentService;
import com.electrofurniture.retail.customers.service.CustomerService;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.*;
import com.electrofurniture.retail.installments.dto.InstallmentDtos;
import com.electrofurniture.retail.installments.entity.*;
import com.electrofurniture.retail.installments.repository.*;
import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.sales.repository.SaleRepository;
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
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreditContractService {

    private final CreditContractRepository contractRepository;
    private final CreditContractItemRepository contractItemRepository;
    private final CreditGuarantorRepository guarantorRepository;
    private final CreditAuditLogRepository auditLogRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final CustomerDocumentService documentService;
    private final ProductRepository productRepository;
    private final SaleRepository saleRepository;
    private final StoreRepository storeRepository;
    private final CashRegisterService cashRegisterService;
    private final InstallmentPlanRepository planRepository;
    private final InstallmentRepository installmentRepository;
    private final InstallmentPaymentRepository paymentRepository;
    private final com.electrofurniture.retail.accounting.service.CentralizedPostingEngine postingEngine;

    @PreAuthorize("hasAuthority('CREDIT_CREATE') or hasAuthority('SALE_CREATE') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_OWNER')")
    @Transactional
    public CreditContractResponse createContract(UUID storeId, CreateCreditContractRequest req, User currentUser) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store", storeId));

        Customer customer = customerRepository.findById(req.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", req.getCustomerId()));

        // 1. Pricing & Financed Calculations (Sections 9, 10, 35)
        BigDecimal cashPrice = req.getCashPrice() != null
                ? req.getCashPrice().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (cashPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("INVALID_CASH_PRICE", "سعر النقد يجب أن يكون أكبر من الصفر");
        }
        String pricingRule = req.getPricingRule() != null ? req.getPricingRule() : "NO_INCREASE";
        BigDecimal increase = BigDecimal.ZERO;

        if ("PERCENTAGE_INCREASE".equalsIgnoreCase(pricingRule)) {
            BigDecimal pct = req.getIncreaseAmount() != null
                    ? req.getIncreaseAmount().setScale(2, RoundingMode.HALF_UP)
                    : new BigDecimal("10.00");
            increase = cashPrice.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else if ("FIXED_INCREASE".equalsIgnoreCase(pricingRule)) {
            increase = req.getIncreaseAmount() != null
                    ? req.getIncreaseAmount().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
        }

        BigDecimal installmentPrice = cashPrice.add(increase).setScale(2, RoundingMode.HALF_UP);
        BigDecimal downPayment = req.getDownPayment() != null
                ? req.getDownPayment().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (downPayment.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("INVALID_DOWN_PAYMENT", "الدفعة الأولى لا يمكن أن تكون سالبة");
        }
        if (downPayment.compareTo(installmentPrice) > 0) {
            throw new BusinessException("INVALID_DOWN_PAYMENT", "Down payment cannot exceed total installment price");
        }

        BigDecimal financedAmount = installmentPrice.subtract(downPayment).setScale(2, RoundingMode.HALF_UP);
        if (financedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("ZERO_FINANCED_AMOUNT", "المبلغ الممول يجب أن يكون أكبر من الصفر");
        }
        int numInstallments = req.getNumInstallments() > 0 ? req.getNumInstallments() : 12;

        // 2. Credit Limit & Overdue Verification (Sections 8, 18)
        BigDecimal currentDebt = customer.getCreditBalance() != null
                ? customer.getCreditBalance().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal newTotalDebt = currentDebt.add(financedAmount).setScale(2, RoundingMode.HALF_UP);

        if (customer.getCreditLimit() != null && customer.getCreditLimit().compareTo(BigDecimal.ZERO) > 0) {
            if (newTotalDebt.compareTo(customer.getCreditLimit()) > 0 && !req.isOverrideLimit()) {
                throw new BusinessException("CREDIT_LIMIT_EXCEEDED",
                        String.format("Credit limit exceeded. Limit: %s DZD, Current Debt: %s DZD, New Requested: %s DZD",
                                customer.getCreditLimit(), currentDebt, financedAmount));
            }
            // Override limit requires explicit manager/owner permission
            if (req.isOverrideLimit()) {
                var secCtx = org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
                boolean canOverride = secCtx != null && secCtx.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("CREDIT_LIMIT_OVERRIDE")
                                   || a.getAuthority().equals("ROLE_MANAGER")
                                   || a.getAuthority().equals("ROLE_OWNER"));
                if (!canOverride) {
                    throw new BusinessException("OVERRIDE_NOT_PERMITTED",
                            "تجاوز حد الائتمان يتطلب صلاحية CREDIT_LIMIT_OVERRIDE أو دور مدير/مالك");
                }
            }
        }

        // Generate unique immutable contract number: CR-YYYY-NNNNNN (Section 17)
        long seq = contractRepository.getNextContractSequence();
        String contractNumber = String.format("CR-%d-%06d", Year.now().getValue(), seq);

        // 3. Create Contract Entity
        CreditContract contract = new CreditContract();
        contract.setStore(store);
        contract.setCustomer(customer);
        if (req.getSaleId() != null) {
            saleRepository.findById(req.getSaleId()).ifPresent(contract::setSale);
        }
        contract.setContractNumber(contractNumber);
        contract.setStatus("ACTIVE");
        contract.setCashPrice(cashPrice);
        contract.setPricingRule(pricingRule);
        contract.setIncreaseAmount(increase);
        contract.setInstallmentPrice(installmentPrice);
        contract.setDownPayment(downPayment);
        contract.setFinancedAmount(financedAmount);
        contract.setNumInstallments(numInstallments);
        contract.setFrequency(req.getFrequency() != null ? req.getFrequency() : "MONTHLY");

        LocalDate firstDue = req.getFirstDueDate() != null ? req.getFirstDueDate() : LocalDate.now().plusMonths(1);
        contract.setFirstDueDate(firstDue);

        BigDecimal baseMonthly = financedAmount.divide(BigDecimal.valueOf(numInstallments), 2, RoundingMode.HALF_UP);
        // last installment absorbs any rounding remainder so sum of installments == financedAmount
        BigDecimal lastInstallment = financedAmount
                .subtract(baseMonthly.multiply(BigDecimal.valueOf(numInstallments - 1L)))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal lastAdjustment = lastInstallment.subtract(baseMonthly).setScale(2, RoundingMode.HALF_UP);
        contract.setInstallmentAmount(baseMonthly);
        contract.setRemainingBalance(financedAmount);

        // Credit checklist completion (Section 5)
        var checklist = documentService.getChecklistStatus(customer.getId());
        contract.setCreditFileCompletionPct(checklist.getCompletionPercentage());
        contract.setGracePeriodDays(3);

        if (req.isOverrideLimit()) {
            contract.setOverrideReason(req.getOverrideReason() != null ? req.getOverrideReason() : "Manager approval override");
            contract.setApprovedBy(currentUser);
            contract.setApprovedAt(Instant.now());
            recordAudit(storeId, currentUser, "OVERRIDE_LIMIT", "CREDIT_CONTRACT", contract.getId(),
                    "Limit: " + customer.getCreditLimit(), "Requested: " + newTotalDebt, contract.getOverrideReason());
        }

        contract.setNotes(req.getNotes());
        contract.setCreatedBy(currentUser);
        contract.setSeller(currentUser);
        if ("PERCENTAGE_INCREASE".equalsIgnoreCase(pricingRule) && req.getIncreaseAmount() != null) {
            contract.setAppliedRatePct(req.getIncreaseAmount().setScale(2, RoundingMode.HALF_UP));
        }
        contract.setRateDurationMonths(numInstallments);
        contract = contractRepository.save(contract);

        // 4. Save Contract Line Items (Section 11)
        if (req.getItems() != null && !req.getItems().isEmpty()) {
            for (ContractItemRequest itemReq : req.getItems()) {
                Product p = (itemReq.getProductId() != null)
                        ? productRepository.findById(itemReq.getProductId()).orElse(null)
                        : null;
                if (p != null) {
                    CreditContractItem item = new CreditContractItem();
                    item.setContract(contract);
                    item.setProduct(p);
                    item.setQuantity(itemReq.getQuantity() > 0 ? itemReq.getQuantity() : 1);
                    BigDecimal itemPrice = (itemReq.getUnitPrice() != null
                            ? itemReq.getUnitPrice()
                            : p.getRetailPrice()).setScale(2, RoundingMode.HALF_UP);
                    item.setUnitPrice(itemPrice);
                    item.setTotalPrice(itemPrice
                            .multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP));
                    item.setNotes(itemReq.getNotes());
                    contractItemRepository.save(item);
                    contract.getItems().add(item);
                }
            }
        }

        // 5. Save Guarantor if provided (Section 31)
        if (req.getGuarantor() != null && req.getGuarantor().getName() != null && !req.getGuarantor().getName().isBlank()) {
            CreditGuarantor g = new CreditGuarantor();
            g.setContract(contract);
            g.setName(req.getGuarantor().getName());
            g.setPhone(req.getGuarantor().getPhone());
            g.setAddress(req.getGuarantor().getAddress());
            g.setIdDocumentType(req.getGuarantor().getIdDocumentType());
            g.setIdDocumentNumber(req.getGuarantor().getIdDocumentNumber());
            g.setRelationship(req.getGuarantor().getRelationship());
            g.setEmployer(req.getGuarantor().getEmployer());
            g.setMonthlyIncome(req.getGuarantor().getMonthlyIncome());
            g.setNotes(req.getGuarantor().getNotes());
            guarantorRepository.save(g);
            contract.getGuarantors().add(g);
        }

        // 6. Generate Installment Schedule (Section 12)
        generateScheduleForContract(contract, baseMonthly, lastAdjustment, firstDue, currentUser);

        // 7. Update Customer Account Balance & Profile
        customer.setCustomerType("CLIENT_FACILITES");
        customerService.updateBalanceAndRecordTransaction(
                customer.getId(),
                "CREDIT_CONTRACT",
                financedAmount,
                contractNumber,
                contract.getId(),
                "عقد تقسيط جديد رقم " + contractNumber,
                currentUser
        );

        // Record Audit log (Section 33)
        recordAudit(storeId, currentUser, "CONTRACT_CREATED", "CREDIT_CONTRACT", contract.getId(),
                null, contractNumber, "Created with financed amount: " + financedAmount + " DZD");

        // 8. SCF Accounting Double-Entry Automatic Posting
        try {
            postingEngine.postInstallmentSale(
                    contract.getId(),
                    contractNumber,
                    LocalDate.now(),
                    storeId,
                    customer.getId(),
                    customer.getName(),
                    contract.getCashPrice(),
                    contract.getIncreaseAmount(),
                    contract.getInstallmentPrice(),
                    contract.getDownPayment(),
                    currentUser != null ? currentUser.getId() : null
            );
        } catch (Exception ex) {
            log.warn("Could not post installment sale to SCF accounting: {}", ex.getMessage());
        }

        log.info("Credit contract {} successfully created for customer {} with {} installments",
                contractNumber, customer.getName(), numInstallments);

        return toContractResponse(contract);
    }

    private void generateScheduleForContract(CreditContract contract, BigDecimal baseMonthly,
                                            BigDecimal lastAdjustment, LocalDate firstDue, User currentUser) {
        // If sale exists, we also link with InstallmentPlan
        InstallmentPlan plan = new InstallmentPlan();
        if (contract.getSale() != null) {
            plan.setSale(contract.getSale());
        }
        plan.setCreditContractId(contract.getId());
        plan.setCustomer(contract.getCustomer());
        plan.setTotalAmount(contract.getInstallmentPrice());
        plan.setDownPayment(contract.getDownPayment());
        plan.setRemainingAmount(contract.getFinancedAmount());
        plan.setNumInstallments(contract.getNumInstallments());
        plan.setFrequency(contract.getFrequency());
        plan.setFirstDueDate(firstDue);
        plan.setInstallmentAmount(baseMonthly);
        plan.setLastInstallmentAdjustment(lastAdjustment);
        plan.setStatus("ACTIVE");
        plan.setCreatedBy(currentUser);

        // Always generate schedule – even for standalone contracts without a linked sale
        plan = planRepository.save(plan);

        for (int i = 1; i <= contract.getNumInstallments(); i++) {
            Installment inst = new Installment();
            inst.setPlan(plan);
            inst.setInstallmentNumber(i);
            BigDecimal due = (i == contract.getNumInstallments())
                    ? baseMonthly.add(lastAdjustment).setScale(2, RoundingMode.HALF_UP)
                    : baseMonthly;
            inst.setAmountDue(due);
            inst.setAmountPaid(BigDecimal.ZERO);
            LocalDate dueDate = calculateDueDate(firstDue, contract.getFrequency(), i - 1);
            inst.setDueDate(dueDate);
            if (dueDate.isAfter(LocalDate.now())) {
                inst.setStatus("PENDING_DUE");
            } else {
                inst.setStatus("DUE");
            }
            installmentRepository.save(inst);
        }
    }

    private LocalDate calculateDueDate(LocalDate startDate, String frequency, int index) {
        if (index == 0) return startDate;
        return switch (frequency.toUpperCase()) {
            case "WEEKLY" -> startDate.plusWeeks(index);
            case "BIWEEKLY" -> startDate.plusWeeks(index * 2L);
            default -> startDate.plusMonths(index);
        };
    }

    @PreAuthorize("hasAuthority('CREDIT_PAYMENT') or hasAuthority('SALE_CREATE') or hasAuthority('ROLE_CASHIER') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_OWNER')")
    @Transactional
    public CreditContractResponse recordPayment(UUID contractId, RecordContractPaymentRequest req, User currentUser) {
        CreditContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("CreditContract", contractId));

        if ("COMPLETED".equals(contract.getStatus()) || "CANCELLED".equals(contract.getStatus())) {
            throw new BusinessException("INVALID_CONTRACT_STATUS", "Cannot record payment on a completed or cancelled contract");
        }

        BigDecimal payAmount = req.getAmount();
        if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("INVALID_AMOUNT", "Payment amount must be greater than zero");
        }

        boolean isCcp = "CCP_TRANSFER".equalsIgnoreCase(req.getPaymentMethod()) || "CCP".equalsIgnoreCase(req.getPaymentMethod());

        // Check if CCP payment: requires employee verification before balance deduction
        if (isCcp) {
            if (req.getTransferReference() != null && !req.getTransferReference().isBlank()) {
                boolean dup = paymentRepository.existsByTransferReferenceAndVerificationStatusNot(
                        req.getTransferReference().trim(), "REJECTED");
                if (dup) {
                    throw new BusinessException("DUPLICATE_TRANSFER", "مرجع التحويل مسجل مسبقاً في النظام ولا يمكن تكراره");
                }
            }

            Optional<InstallmentPlan> optPlan = planRepository.findByCreditContractId(contract.getId());
            if (optPlan.isPresent()) {
                InstallmentPlan plan = optPlan.get();
                Installment targetInst = null;
                if (req.getInstallmentId() != null) {
                    targetInst = installmentRepository.findById(req.getInstallmentId()).orElse(null);
                }
                if (targetInst == null) {
                    targetInst = plan.getInstallments().stream()
                            .filter(i -> !"PAID".equals(i.getStatus()) && !"PENDING_VERIFICATION".equals(i.getStatus()))
                            .findFirst()
                            .orElse(null);
                }

                if (targetInst != null) {
                    targetInst.setStatus("PENDING_VERIFICATION");
                    installmentRepository.save(targetInst);

                    InstallmentPayment payment = new InstallmentPayment();
                    payment.setPlan(plan);
                    payment.setInstallment(targetInst);
                    payment.setAmount(payAmount);
                    payment.setPaymentMethod("CCP_TRANSFER");
                    payment.setReference(req.getReference());
                    payment.setTransferReference(req.getTransferReference());
                    payment.setTransferDate(req.getTransferDate() != null ? req.getTransferDate() : LocalDate.now());
                    payment.setSlipPath(req.getSlipPath());
                    payment.setVerificationStatus("PENDING_VERIFICATION");
                    payment.setCreatedBy(currentUser);
                    paymentRepository.save(payment);
                }
            }

            recordAudit(contract.getStore().getId(), currentUser, "CCP_PAYMENT_SUBMITTED", "CREDIT_CONTRACT",
                    contract.getId(), payAmount.toString(), contract.getContractNumber(),
                    "CCP payment submitted for verification. Ref: " + req.getTransferReference());

            return toContractResponse(contract);
        }

        // Direct cash or card payment
        BigDecimal newRemaining = contract.getRemainingBalance().subtract(payAmount);
        if (newRemaining.compareTo(BigDecimal.ZERO) < 0) {
            newRemaining = BigDecimal.ZERO;
        }
        contract.setRemainingBalance(newRemaining);

        if (newRemaining.compareTo(BigDecimal.ZERO) == 0) {
            contract.setStatus("COMPLETED");
        } else {
            contract.setStatus("PARTIALLY_PAID");
        }
        contractRepository.save(contract);

        // Update schedule installment
        Optional<InstallmentPlan> optPlan = planRepository.findByCreditContractId(contract.getId());
        if (optPlan.isPresent()) {
            InstallmentPlan plan = optPlan.get();
            Installment targetInst = null;
            if (req.getInstallmentId() != null) {
                targetInst = installmentRepository.findById(req.getInstallmentId()).orElse(null);
            }
            if (targetInst == null) {
                targetInst = plan.getInstallments().stream()
                        .filter(i -> !"PAID".equals(i.getStatus()))
                        .findFirst()
                        .orElse(null);
            }
            if (targetInst != null) {
                BigDecimal newPaid = targetInst.getAmountPaid().add(payAmount);
                targetInst.setAmountPaid(newPaid);
                if (newPaid.compareTo(targetInst.getAmountDue()) >= 0) {
                    targetInst.setStatus("PAID");
                    targetInst.setPaidDate(Instant.now());
                } else {
                    targetInst.setStatus("PARTIAL");
                }
                installmentRepository.save(targetInst);

                InstallmentPayment payment = new InstallmentPayment();
                payment.setPlan(plan);
                payment.setInstallment(targetInst);
                payment.setAmount(payAmount);
                payment.setPaymentMethod(req.getPaymentMethod() != null ? req.getPaymentMethod() : "CASH");
                payment.setReference(req.getReference());
                payment.setVerificationStatus("VERIFIED");
                payment.setVerifiedBy(currentUser);
                payment.setVerifiedAt(Instant.now());
                payment.setCreatedBy(currentUser);
                paymentRepository.save(payment);

                // SCF Accounting double entry
                try {
                    postingEngine.postInstallmentPayment(
                            payment.getId(),
                            "INST-" + targetInst.getInstallmentNumber(),
                            contract.getContractNumber(),
                            LocalDate.now(),
                            contract.getStore().getId(),
                            contract.getCustomer().getId(),
                            contract.getCustomer().getName(),
                            payAmount,
                            payment.getPaymentMethod(),
                            currentUser != null ? currentUser.getId() : null
                    );
                } catch (Exception ex) {
                    log.warn("Could not post installment payment to SCF: {}", ex.getMessage());
                }
            }
        }

        // Update customer debt balance
        customerService.updateBalanceAndRecordTransaction(
                contract.getCustomer().getId(),
                "INSTALLMENT_PAYMENT",
                payAmount.negate(),
                contract.getContractNumber(),
                contract.getId(),
                "دفعة سداد لعقد التقسيط " + contract.getContractNumber(),
                currentUser
        );

        // Cash register integration (Section 36)
        if ("CASH".equalsIgnoreCase(req.getPaymentMethod())) {
            Optional<CashRegister> reg = cashRegisterService.findOpenRegisterForStore(contract.getStore().getId(), currentUser.getId());
            reg.ifPresent(r -> cashRegisterService.recordCashMovement(
                    r.getId(), "PAYMENT_IN", payAmount, "INSTALLMENT",
                    contract.getId(), "Installment payment for contract " + contract.getContractNumber(), currentUser
            ));
        }

        recordAudit(contract.getStore().getId(), currentUser, "PAYMENT_RECORDED", "CREDIT_CONTRACT",
                contract.getId(), payAmount.toString(), contract.getContractNumber(),
                "Payment recorded via " + req.getPaymentMethod());

        return toContractResponse(contract);
    }

    @PreAuthorize("hasAuthority('CREDIT_PAYMENT') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_OWNER')")
    @Transactional
    public CreditContractResponse settleEarly(UUID contractId, EarlySettlementRequest req, User currentUser) {
        CreditContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("CreditContract", contractId));

        if (!"ACTIVE".equals(contract.getStatus()) && !"PARTIALLY_PAID".equals(contract.getStatus()) && !"OVERDUE".equals(contract.getStatus())) {
            throw new BusinessException("CANNOT_SETTLE", "Contract is not in an active or payable state");
        }

        BigDecimal remaining = contract.getRemainingBalance();
        BigDecimal discount = req.getDiscountAmount() != null ? req.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal finalPayment = remaining.subtract(discount);

        contract.setRemainingBalance(BigDecimal.ZERO);
        contract.setStatus("SETTLED_EARLY");
        contractRepository.save(contract);

        customerService.updateBalanceAndRecordTransaction(
                contract.getCustomer().getId(),
                "EARLY_SETTLEMENT",
                remaining.negate(),
                contract.getContractNumber(),
                contract.getId(),
                "تسوية مبكرة كاملة لعقد التقسيط " + contract.getContractNumber() + " (خصم: " + discount + " دج)",
                currentUser
        );

        recordAudit(contract.getStore().getId(), currentUser, "EARLY_SETTLEMENT", "CREDIT_CONTRACT",
                contract.getId(), remaining.toString(), "0.00",
                "Full early settlement. Final payment: " + finalPayment + " DZD, Discount: " + discount + " DZD");

        return toContractResponse(contract);
    }

    @PreAuthorize("hasAuthority('CREDIT_CANCEL') or hasAuthority('ROLE_OWNER') or hasAuthority('ROLE_MANAGER')")
    @Transactional
    public CreditContractResponse cancelContract(UUID contractId, String reason, User currentUser) {
        CreditContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("CreditContract", contractId));

        if ("COMPLETED".equals(contract.getStatus())) {
            throw new BusinessException("CANNOT_CANCEL", "Completed contract cannot be cancelled");
        }

        BigDecimal remainingToReverse = contract.getRemainingBalance();
        contract.setStatus("CANCELLED");
        contract.setNotes((contract.getNotes() != null ? contract.getNotes() + "\n" : "") + "سبب الإلغاء: " + reason);
        contractRepository.save(contract);

        if (remainingToReverse.compareTo(BigDecimal.ZERO) > 0) {
            customerService.updateBalanceAndRecordTransaction(
                    contract.getCustomer().getId(),
                    "CONTRACT_CANCELLED",
                    remainingToReverse.negate(),
                    contract.getContractNumber(),
                    contract.getId(),
                    "إلغاء عقد التقسيط " + contract.getContractNumber() + " بسبب: " + reason,
                    currentUser
            );
        }

        recordAudit(contract.getStore().getId(), currentUser, "CONTRACT_CANCELLED", "CREDIT_CONTRACT",
                contract.getId(), "ACTIVE", "CANCELLED", reason);

        return toContractResponse(contract);
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public Page<CreditContractResponse> searchContracts(UUID storeId, String status, String search, Pageable pageable, User currentUser) {
        String pattern = (search == null || search.trim().isBlank()) ? null : ("%" + search.trim().toLowerCase() + "%");
        boolean isOnlySeller = currentUser != null && currentUser.getRoles().stream()
                .anyMatch(r -> "INSTALLMENT_SELLER".equalsIgnoreCase(r.getName()) || "SELLER".equalsIgnoreCase(r.getName()))
                && currentUser.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("CREDIT_APPROVE")
                || a.getAuthority().equals("ROLE_MANAGER") || a.getAuthority().equals("ROLE_OWNER"));

        if (isOnlySeller) {
            return contractRepository.searchContractsBySeller(storeId, currentUser.getId(), status, pattern, pageable)
                    .map(this::toContractResponse);
        }
        return contractRepository.searchContracts(storeId, status, pattern, pageable)
                .map(this::toContractResponse);
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW') or hasAuthority('ROLE_OWNER')")
    @Transactional(readOnly = true)
    public Page<CreditContractResponse> searchContracts(UUID storeId, String status, String search, Pageable pageable) {
        String pattern = (search == null || search.trim().isBlank()) ? null : ("%" + search.trim().toLowerCase() + "%");
        return contractRepository.searchContracts(storeId, status, pattern, pageable)
                .map(this::toContractResponse);
    }

    @PreAuthorize("hasAuthority('CREDIT_VERIFY_CCP') or hasAuthority('ROLE_MANAGER') or hasAuthority('ROLE_OWNER')")
    @Transactional
    public CcpVerificationItemResponse verifyCcpPayment(UUID paymentId, VerifyCcpPaymentRequest req, User currentUser) {
        InstallmentPayment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("InstallmentPayment", paymentId));

        if (!"PENDING_VERIFICATION".equals(payment.getVerificationStatus())) {
            throw new BusinessException("ALREADY_PROCESSED", "هذه العملية تمت معالجتها مسبقاً");
        }

        Installment inst = payment.getInstallment();
        InstallmentPlan plan = payment.getPlan();
        CreditContract contract = null;
        if (plan != null && plan.getCreditContractId() != null) {
            contract = contractRepository.findById(plan.getCreditContractId()).orElse(null);
        }

        if (req.isApproved()) {
            payment.setVerificationStatus("VERIFIED");
            payment.setVerifiedBy(currentUser);
            payment.setVerifiedAt(Instant.now());
            paymentRepository.save(payment);

            BigDecimal payAmount = payment.getAmount();

            if (inst != null) {
                BigDecimal newPaid = inst.getAmountPaid().add(payAmount);
                inst.setAmountPaid(newPaid);
                if (newPaid.compareTo(inst.getAmountDue()) >= 0) {
                    inst.setStatus("PAID");
                    inst.setPaidDate(Instant.now());
                } else {
                    inst.setStatus("PARTIAL");
                }
                installmentRepository.save(inst);
            }

            if (contract != null) {
                BigDecimal newRemaining = contract.getRemainingBalance().subtract(payAmount);
                if (newRemaining.compareTo(BigDecimal.ZERO) < 0) newRemaining = BigDecimal.ZERO;
                contract.setRemainingBalance(newRemaining);
                if (newRemaining.compareTo(BigDecimal.ZERO) == 0) {
                    contract.setStatus("COMPLETED");
                } else {
                    contract.setStatus("PARTIALLY_PAID");
                }
                contractRepository.save(contract);

                customerService.updateBalanceAndRecordTransaction(
                        contract.getCustomer().getId(),
                        "INSTALLMENT_PAYMENT",
                        payAmount.negate(),
                        "CCP-" + (payment.getTransferReference() != null ? payment.getTransferReference() : "REF"),
                        contract.getId(),
                        "دفعة تحويل بريد الجزائر CCP مؤكدة - مرجع: " + payment.getTransferReference(),
                        currentUser
                );

                try {
                    postingEngine.postInstallmentPayment(
                            payment.getId(),
                            "CCP-" + payment.getTransferReference(),
                            contract.getContractNumber(),
                            LocalDate.now(),
                            contract.getStore().getId(),
                            contract.getCustomer().getId(),
                            contract.getCustomer().getName(),
                            payAmount,
                            "CCP_TRANSFER",
                            currentUser != null ? currentUser.getId() : null
                    );
                } catch (Exception ex) {
                    log.warn("Could not post CCP payment to SCF accounting: {}", ex.getMessage());
                }

                recordAudit(contract.getStore().getId(), currentUser, "CCP_PAYMENT_VERIFIED", "CREDIT_CONTRACT",
                        contract.getId(), payAmount.toString(), contract.getContractNumber(),
                        "Verified by " + currentUser.getUsername());
            }
        } else {
            payment.setVerificationStatus("REJECTED");
            payment.setRejectionReason(req.getRejectionReason() != null ? req.getRejectionReason() : "تم رفض الوصل من قبل الإدارة");
            payment.setVerifiedBy(currentUser);
            payment.setVerifiedAt(Instant.now());
            paymentRepository.save(payment);

            if (inst != null) {
                if (inst.getDueDate().isBefore(LocalDate.now())) {
                    inst.setStatus("OVERDUE");
                } else if (inst.getDueDate().isEqual(LocalDate.now())) {
                    inst.setStatus("DUE");
                } else {
                    inst.setStatus("PENDING_DUE");
                }
                installmentRepository.save(inst);
            }

            if (contract != null) {
                recordAudit(contract.getStore().getId(), currentUser, "CCP_PAYMENT_REJECTED", "CREDIT_CONTRACT",
                        contract.getId(), payment.getAmount().toString(), contract.getContractNumber(),
                        "Rejected reason: " + payment.getRejectionReason());
            }
        }

        return toCcpVerificationResponse(payment);
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public List<CcpVerificationItemResponse> getPendingCcpPayments(UUID storeId) {
        return paymentRepository.findByVerificationStatusOrderByPaymentDateDesc("PENDING_VERIFICATION")
                .stream()
                .map(this::toCcpVerificationResponse)
                .toList();
    }

    private CcpVerificationItemResponse toCcpVerificationResponse(InstallmentPayment p) {
        String contractNo = "-";
        UUID contractId = null;
        UUID customerId = null;
        String custName = "-";
        String custPhone = "-";

        if (p.getPlan() != null) {
            contractId = p.getPlan().getCreditContractId();
            if (contractId != null) {
                CreditContract c = contractRepository.findById(contractId).orElse(null);
                if (c != null) {
                    contractNo = c.getContractNumber();
                    customerId = c.getCustomerId();
                    custName = c.getCustomerName();
                    custPhone = c.getCustomerPhone();
                }
            } else if (p.getPlan().getCustomer() != null) {
                customerId = p.getPlan().getCustomer().getId();
                custName = p.getPlan().getCustomer().getName();
                custPhone = p.getPlan().getCustomer().getPhone1();
            }
        }

        return CcpVerificationItemResponse.builder()
                .paymentId(p.getId())
                .contractId(contractId)
                .contractNumber(contractNo)
                .customerId(customerId)
                .customerName(custName)
                .customerPhone(custPhone)
                .amount(p.getAmount())
                .transferReference(p.getTransferReference())
                .transferDate(p.getTransferDate())
                .slipPath(p.getSlipPath())
                .paymentDate(p.getPaymentDate())
                .verificationStatus(p.getVerificationStatus())
                .createdByUsername(p.getCreatedByUsername())
                .build();
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public List<InstallmentDtos.InstallmentResponse> getContractInstallments(UUID contractId) {
        Optional<InstallmentPlan> optPlan = planRepository.findByCreditContractId(contractId);
        if (optPlan.isPresent()) {
            return optPlan.get().getInstallments().stream()
                    .sorted(Comparator.comparingInt(Installment::getInstallmentNumber))
                    .map(i -> {
                        BigDecimal paid = i.getAmountPaid() != null ? i.getAmountPaid() : BigDecimal.ZERO;
                        BigDecimal rem = i.getAmountDue().subtract(paid).max(BigDecimal.ZERO);
                        return InstallmentDtos.InstallmentResponse.builder()
                                .id(i.getId())
                                .planId(i.getPlan() != null ? i.getPlan().getId() : null)
                                .installmentNumber(i.getInstallmentNumber())
                                .amountDue(i.getAmountDue())
                                .amountPaid(paid)
                                .remainingAmount(rem)
                                .dueDate(i.getDueDate())
                                .paidDate(i.getPaidDate())
                                .status(i.getStatus())
                                .build();
                    })
                    .toList();
        }
        return Collections.emptyList();
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public List<InstallmentReminderItem> getReminders(UUID storeId, int leadDays) {
        LocalDate targetDate = LocalDate.now().plusDays(leadDays > 0 ? leadDays : 3);
        List<Installment> list = installmentRepository.findUpcomingAndOverdueInstallments(targetDate);
        LocalDate today = LocalDate.now();

        List<InstallmentReminderItem> reminders = new ArrayList<>();
        for (Installment inst : list) {
            InstallmentPlan plan = inst.getPlan();
            if (plan == null) continue;

            String contractNo = "-";
            UUID contractId = plan.getCreditContractId();
            String custName = plan.getCustomer() != null ? plan.getCustomer().getName() : "-";
            String custPhone = plan.getCustomer() != null ? plan.getCustomer().getPhone1() : "-";
            UUID custId = plan.getCustomer() != null ? plan.getCustomer().getId() : null;

            if (contractId != null) {
                CreditContract c = contractRepository.findById(contractId).orElse(null);
                if (c != null) {
                    contractNo = c.getContractNumber();
                    custName = c.getCustomerName();
                    custPhone = c.getCustomerPhone();
                    custId = c.getCustomerId();
                }
            }

            long daysOverdue = 0;
            if (inst.getDueDate().isBefore(today)) {
                daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(inst.getDueDate(), today);
            }

            BigDecimal remaining = inst.getAmountDue().subtract(inst.getAmountPaid()).max(BigDecimal.ZERO);

            String msg = String.format("عزيزي الزبون %s، نذكركم بموعد استحقاق القسط رقم %d لعقدكم %s بمبلغ %s دج بتاريخ %s. شكراً لوفائكم.",
                    custName, inst.getInstallmentNumber(), contractNo, remaining, inst.getDueDate());

            reminders.add(InstallmentReminderItem.builder()
                    .contractId(contractId)
                    .contractNumber(contractNo)
                    .customerId(custId)
                    .customerName(custName)
                    .customerPhone(custPhone)
                    .installmentNumber(inst.getInstallmentNumber())
                    .amountDue(inst.getAmountDue())
                    .amountPaid(inst.getAmountPaid())
                    .remainingAmount(remaining)
                    .dueDate(inst.getDueDate())
                    .status(inst.getStatus())
                    .daysOverdue(daysOverdue)
                    .reminderMessage(msg)
                    .build());
        }
        return reminders;
    }

    @PreAuthorize("hasAuthority('CREDIT_VIEW')")
    @Transactional(readOnly = true)
    public CreditDashboardStats getDashboardStats(UUID storeId) {
        long activeCount = contractRepository.countActiveContracts(storeId);
        BigDecimal totalOutstanding = contractRepository.sumTotalOutstandingBalance(storeId);
        long completedCount = contractRepository.countCompletedContracts(storeId);

        // Fetch overdue and due installments
        LocalDate today = LocalDate.now();
        LocalDate weekEnd = today.plusDays(7);

        long dueToday = installmentRepository.countDueBetween(storeId, today, today);
        long dueThisWeek = installmentRepository.countDueBetween(storeId, today, weekEnd);
        long overdue = installmentRepository.countOverdue(storeId, today);

        return CreditDashboardStats.builder()
                .activeContractsCount(activeCount)
                .totalOutstandingBalance(totalOutstanding)
                .dueTodayCount(dueToday)
                .dueThisWeekCount(dueThisWeek)
                .overdueCount(overdue)
                .completedContractsCount(completedCount)
                .build();
    }

    private void recordAudit(UUID storeId, User user, String action, String entityType, UUID entityId,
                            String oldVal, String newVal, String reason) {
        Store store = storeRepository.findById(storeId).orElse(null);
        if (store == null) return;

        CreditAuditLog logEntry = new CreditAuditLog();
        logEntry.setStore(store);
        logEntry.setUser(user);
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        logEntry.setPreviousValue(oldVal);
        logEntry.setNewValue(newVal);
        logEntry.setReason(reason);
        auditLogRepository.save(logEntry);
    }

    public CreditContractResponse toContractResponse(CreditContract c) {
        List<ContractItemResponse> itemDtos = c.getItems().stream().map(i -> ContractItemResponse.builder()
                .id(i.getId())
                .productId(i.getProductId())
                .productNameAr(i.getProductNameAr())
                .productSku(i.getProductSku())
                .quantity(i.getQuantity())
                .unitPrice(i.getUnitPrice())
                .totalPrice(i.getTotalPrice())
                .build()).toList();

        List<GuarantorResponse> guarantorDtos = c.getGuarantors().stream().map(g -> GuarantorResponse.builder()
                .id(g.getId())
                .name(g.getName())
                .phone(g.getPhone())
                .address(g.getAddress())
                .idDocumentType(g.getIdDocumentType())
                .idDocumentNumber(g.getIdDocumentNumber())
                .relationship(g.getRelationship())
                .build()).toList();

        return CreditContractResponse.builder()
                .id(c.getId())
                .contractNumber(c.getContractNumber())
                .customerId(c.getCustomerId())
                .customerName(c.getCustomerName())
                .customerPhone(c.getCustomerPhone())
                .saleId(c.getSaleId())
                .invoiceNumber(c.getInvoiceNumber())
                .status(c.getStatus())
                .cashPrice(c.getCashPrice())
                .pricingRule(c.getPricingRule())
                .increaseAmount(c.getIncreaseAmount())
                .installmentPrice(c.getInstallmentPrice())
                .downPayment(c.getDownPayment())
                .financedAmount(c.getFinancedAmount())
                .numInstallments(c.getNumInstallments())
                .frequency(c.getFrequency())
                .firstDueDate(c.getFirstDueDate())
                .installmentAmount(c.getInstallmentAmount())
                .remainingBalance(c.getRemainingBalance())
                .creditFileCompletionPct(c.getCreditFileCompletionPct())
                .gracePeriodDays(c.getGracePeriodDays())
                .approvedByUsername(c.getApprovedByUsername())
                .approvedAt(c.getApprovedAt())
                .overrideReason(c.getOverrideReason())
                .notes(c.getNotes())
                .sellerId(c.getSeller() != null ? c.getSeller().getId() : null)
                .sellerName(c.getSellerName())
                .appliedRatePct(c.getAppliedRatePct())
                .rateDurationMonths(c.getRateDurationMonths())
                .createdAt(c.getCreatedAt())
                .items(itemDtos)
                .guarantors(guarantorDtos)
                .schedule(getContractInstallments(c.getId()))
                .build();
    }
}
