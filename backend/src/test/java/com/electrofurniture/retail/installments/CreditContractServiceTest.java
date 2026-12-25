package com.electrofurniture.retail.installments;

import com.electrofurniture.retail.cash.service.CashRegisterService;
import com.electrofurniture.retail.common.exception.BusinessException;
import com.electrofurniture.retail.customers.entity.Customer;
import com.electrofurniture.retail.customers.repository.CustomerRepository;
import com.electrofurniture.retail.customers.service.CustomerDocumentService;
import com.electrofurniture.retail.customers.service.CustomerService;
import com.electrofurniture.retail.installments.dto.CreditContractDtos.*;
import com.electrofurniture.retail.installments.entity.CreditContract;
import com.electrofurniture.retail.installments.repository.*;
import com.electrofurniture.retail.installments.service.CreditContractService;
import com.electrofurniture.retail.products.repository.ProductRepository;
import com.electrofurniture.retail.sales.repository.SaleRepository;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.electrofurniture.retail.users.entity.Role;
import com.electrofurniture.retail.users.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditContractServiceTest {

    @Mock private CreditContractRepository contractRepository;
    @Mock private CreditContractItemRepository contractItemRepository;
    @Mock private CreditGuarantorRepository guarantorRepository;
    @Mock private CreditAuditLogRepository auditLogRepository;
    @Mock private CreditSettingsRepository settingsRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerService customerService;
    @Mock private CustomerDocumentService documentService;
    @Mock private ProductRepository productRepository;
    @Mock private SaleRepository saleRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private CashRegisterService cashRegisterService;
    @Mock private InstallmentPlanRepository planRepository;
    @Mock private InstallmentRepository installmentRepository;
    @Mock private InstallmentPaymentRepository paymentRepository;

    @InjectMocks
    private CreditContractService creditContractService;

    private Store store;
    private Customer customer;
    private User manager;
    private UUID storeId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        storeId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        store = new Store();
        store.setId(storeId);
        store.setName("Baytkum Store");

        customer = new Customer();
        customer.setId(customerId);
        customer.setName("Mohamed Benali");
        customer.setPhone1("0555123456");
        customer.setCreditBalance(BigDecimal.ZERO);
        customer.setCreditLimit(new BigDecimal("500000.00"));

        Role managerRole = new Role();
        managerRole.setName("ROLE_MANAGER");

        manager = new User();
        manager.setId(UUID.randomUUID());
        manager.setUsername("manager");
        manager.setRoles(java.util.Set.of(managerRole));
        manager.setStore(store);
    }

    @Test
    @DisplayName("Should create credit contract with percentage increase and financed amount")
    void testCreateContractPercentageIncrease() {
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(contractRepository.getNextContractSequence()).thenReturn(101L);

        when(documentService.getChecklistStatus(customerId)).thenReturn(
                com.electrofurniture.retail.customers.dto.CustomerDocumentDtos.CreditChecklistStatus.builder()
                        .completionPercentage(85)
                        .overallStatus("COMPLETE")
                        .build()
        );

        when(contractRepository.save(any(CreditContract.class))).thenAnswer(invocation -> {
            CreditContract c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            c.setItems(new ArrayList<>());
            c.setGuarantors(new ArrayList<>());
            return c;
        });

        CreateCreditContractRequest req = CreateCreditContractRequest.builder()
                .customerId(customerId)
                .cashPrice(new BigDecimal("300000.00"))
                .pricingRule("PERCENTAGE_INCREASE")
                .increaseAmount(new BigDecimal("10.0")) // 10% = 30,000 DA
                .downPayment(new BigDecimal("60000.00"))
                .numInstallments(12)
                .frequency("MONTHLY")
                .firstDueDate(LocalDate.now().plusMonths(1))
                .build();

        CreditContractResponse resp = creditContractService.createContract(storeId, req, manager);

        assertThat(resp).isNotNull();
        assertThat(resp.getContractNumber()).contains(String.valueOf(LocalDate.now().getYear()));
        assertThat(resp.getCashPrice()).isEqualByComparingTo("300000.00");
        assertThat(resp.getInstallmentPrice()).isEqualByComparingTo("330000.00");
        assertThat(resp.getDownPayment()).isEqualByComparingTo("60000.00");
        assertThat(resp.getFinancedAmount()).isEqualByComparingTo("270000.00");
        assertThat(resp.getStatus()).isEqualTo("ACTIVE");

        verify(customerService).updateBalanceAndRecordTransaction(
                eq(customerId), eq("CREDIT_CONTRACT"), eq(new BigDecimal("270000.00")),
                any(), any(), any(), eq(manager)
        );
    }

    @Test
    @DisplayName("Should reject contract exceeding credit limit without override")
    void testRejectCreditLimitExceededWithoutOverride() {
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        customer.setCreditBalance(new BigDecimal("400000.00"));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        CreateCreditContractRequest req = CreateCreditContractRequest.builder()
                .customerId(customerId)
                .cashPrice(new BigDecimal("200000.00"))
                .pricingRule("NO_INCREASE")
                .downPayment(BigDecimal.ZERO)
                .numInstallments(6)
                .overrideLimit(false)
                .build();

        assertThatThrownBy(() -> creditContractService.createContract(storeId, req, manager))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Credit limit exceeded");
    }

    @Test
    @DisplayName("Should record partial payment and update contract remaining balance")
    void testRecordPartialPayment() {
        UUID contractId = UUID.randomUUID();
        CreditContract contract = new CreditContract();
        contract.setId(contractId);
        contract.setContractNumber("CR-2026-000045");
        contract.setStore(store);
        contract.setCustomer(customer);
        contract.setStatus("ACTIVE");
        contract.setFinancedAmount(new BigDecimal("270000.00"));
        contract.setRemainingBalance(new BigDecimal("270000.00"));

        when(contractRepository.findById(contractId)).thenReturn(Optional.of(contract));
        when(contractRepository.save(any())).thenReturn(contract);

        RecordContractPaymentRequest payReq = RecordContractPaymentRequest.builder()
                .amount(new BigDecimal("50000.00"))
                .paymentMethod("CASH")
                .build();

        CreditContractResponse resp = creditContractService.recordPayment(contractId, payReq, manager);

        assertThat(resp.getRemainingBalance()).isEqualByComparingTo("220000.00");
        assertThat(resp.getStatus()).isEqualTo("PARTIALLY_PAID");

        verify(customerService).updateBalanceAndRecordTransaction(
                eq(customerId), eq("INSTALLMENT_PAYMENT"), eq(new BigDecimal("-50000.00")),
                eq("CR-2026-000045"), eq(contractId), any(), eq(manager)
        );
    }

    @Test
    @DisplayName("Should execute early full settlement with discount and mark SETTLED_EARLY")
    void testEarlySettlement() {
        UUID contractId = UUID.randomUUID();
        CreditContract contract = new CreditContract();
        contract.setId(contractId);
        contract.setContractNumber("CR-2026-000045");
        contract.setStore(store);
        contract.setCustomer(customer);
        contract.setStatus("ACTIVE");
        contract.setFinancedAmount(new BigDecimal("100000.00"));
        contract.setRemainingBalance(new BigDecimal("100000.00"));

        when(contractRepository.findById(contractId)).thenReturn(Optional.of(contract));
        when(contractRepository.save(any())).thenReturn(contract);

        EarlySettlementRequest req = EarlySettlementRequest.builder()
                .discountAmount(new BigDecimal("5000.00"))
                .paymentMethod("CASH")
                .notes("Early settlement bonus")
                .build();

        CreditContractResponse resp = creditContractService.settleEarly(contractId, req, manager);

        assertThat(resp.getRemainingBalance()).isEqualByComparingTo("0.00");
        assertThat(resp.getStatus()).isEqualTo("SETTLED_EARLY");

        verify(customerService).updateBalanceAndRecordTransaction(
                eq(customerId), eq("EARLY_SETTLEMENT"), eq(new BigDecimal("-100000.00")),
                eq("CR-2026-000045"), eq(contractId), any(), eq(manager)
        );
    }

    @Test
    @DisplayName("Should cancel contract and reverse debt non-destructively")
    void testCancelContract() {
        UUID contractId = UUID.randomUUID();
        CreditContract contract = new CreditContract();
        contract.setId(contractId);
        contract.setContractNumber("CR-2026-000045");
        contract.setStore(store);
        contract.setCustomer(customer);
        contract.setStatus("ACTIVE");
        contract.setRemainingBalance(new BigDecimal("150000.00"));

        when(contractRepository.findById(contractId)).thenReturn(Optional.of(contract));
        when(contractRepository.save(any())).thenReturn(contract);

        CreditContractResponse resp = creditContractService.cancelContract(contractId, "Customer requested return", manager);

        assertThat(resp.getStatus()).isEqualTo("CANCELLED");
        verify(customerService).updateBalanceAndRecordTransaction(
                eq(customerId), eq("CONTRACT_CANCELLED"), eq(new BigDecimal("-150000.00")),
                eq("CR-2026-000045"), eq(contractId), any(), eq(manager)
        );
    }
}
