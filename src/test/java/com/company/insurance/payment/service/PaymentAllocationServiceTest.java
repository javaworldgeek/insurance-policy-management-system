
package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentAllocationResponse;
import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PaymentStatus;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PremiumObligationRepository;
import com.company.insurance.policy.entity.PolicyPeriod;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentAllocationServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PremiumObligationRepository premiumObligationRepository;

    @Mock
    private PaymentAllocationRepository paymentAllocationRepository;

    @Mock
    private ObligationBalanceService obligationBalanceService;

    private PaymentAllocationService paymentAllocationService;

    private UUID paymentId;
    private UUID policyPeriodId;

    private Payment payment;
    private PolicyPeriod policyPeriod;

    @BeforeEach
    void setUp() {

        paymentId = UUID.randomUUID();
        policyPeriodId = UUID.randomUUID();

        policyPeriod = mock(PolicyPeriod.class);

        payment = createPayment(PaymentStatus.SUCCEEDED);

        paymentAllocationService = new PaymentAllocationService(
                paymentRepository,
                premiumObligationRepository,
                paymentAllocationRepository,
                obligationBalanceService
        );
    }

    // =========================================================
    // SUCCESSFUL ALLOCATION TESTS
    // =========================================================

    @Test
    void shouldAllocatePaymentSuccessfully() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation obligation =
                createObligation("OBL-001", "10000.00");

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(new BigDecimal("10000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(obligation));

        when(obligationBalanceService.getOutstandingAmount(obligation))
                .thenReturn(
                        new BigDecimal("10000.00"),
                        BigDecimal.ZERO
                );

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        assertNotNull(response);

        assertEquals(
                new BigDecimal("10000.00"),
                response.totalAllocatedAmount()
        );

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.unallocatedAmount()
        );

        assertEquals(1, response.allocations().size());

        assertEquals(
                ObligationStatus.SETTLED,
                obligation.getStatus()
        );

        ArgumentCaptor<List<PaymentAllocation>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(paymentAllocationRepository)
                .saveAllAndFlush(captor.capture());

        List<PaymentAllocation> allocations = captor.getValue();

        assertEquals(1, allocations.size());

        PaymentAllocation allocation = allocations.get(0);

        assertEquals(payment, allocation.getPayment());

        assertEquals(
                obligation,
                allocation.getPremiumObligation()
        );

        assertEquals(
                new BigDecimal("10000.00"),
                allocation.getAllocatedAmount()
        );

        assertEquals(
                AllocationType.ALLOCATION,
                allocation.getAllocationType()
        );
    }

    @Test
    void shouldAllocatePaymentUsingFifoOrder() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation oldest =
                createObligation("OBL-001", "5000.00");

        PremiumObligation newest =
                createObligation("OBL-002", "5000.00");

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(new BigDecimal("7000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(oldest, newest));

        when(obligationBalanceService.getOutstandingAmount(oldest))
                .thenReturn(
                        new BigDecimal("5000.00"),
                        BigDecimal.ZERO
                );

        when(obligationBalanceService.getOutstandingAmount(newest))
                .thenReturn(
                        new BigDecimal("5000.00"),
                        new BigDecimal("3000.00")
                );

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        assertMoneyEquals(
                new BigDecimal("7000.00"),
                response.totalAllocatedAmount()
        );

        assertEquals(
                ObligationStatus.SETTLED,
                oldest.getStatus()
        );

        assertEquals(
                ObligationStatus.PARTIALLY_SETTLED,
                newest.getStatus()
        );

        ArgumentCaptor<List<PaymentAllocation>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(paymentAllocationRepository)
                .saveAllAndFlush(captor.capture());

        List<PaymentAllocation> allocations = captor.getValue();

        assertEquals(2, allocations.size());

        assertEquals(
                oldest,
                allocations.get(0).getPremiumObligation()
        );

        assertMoneyEquals(
                new BigDecimal("5000.00"),
                allocations.get(0).getAllocatedAmount()
        );

        assertEquals(
                newest,
                allocations.get(1).getPremiumObligation()
        );

        assertMoneyEquals(
                new BigDecimal("2000.00"),
                allocations.get(1).getAllocatedAmount()
        );
    }

    // =========================================================
    // PARTIAL AND EXCESS PAYMENT TESTS
    // =========================================================

    @Test
    void shouldSupportPartialAllocation() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation obligation =
                createObligation("OBL-003", "10000.00");

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(new BigDecimal("4000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(obligation));

        when(obligationBalanceService.getOutstandingAmount(obligation))
                .thenReturn(
                        new BigDecimal("10000.00"),
                        new BigDecimal("6000.00")
                );

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.totalAllocatedAmount()
        );

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.unallocatedAmount()
        );

        assertEquals(
                ObligationStatus.PARTIALLY_SETTLED,
                obligation.getStatus()
        );

        verify(paymentAllocationRepository)
                .saveAllAndFlush(anyList());
    }

    @Test
    void shouldLeaveExcessPaymentUnallocated() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation obligation =
                createObligation("OBL-004", "6000.00");

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(new BigDecimal("10000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(obligation));

        when(obligationBalanceService.getOutstandingAmount(obligation))
                .thenReturn(
                        new BigDecimal("6000.00"),
                        BigDecimal.ZERO
                );

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        assertMoneyEquals(
                new BigDecimal("6000.00"),
                response.totalAllocatedAmount()
        );

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.unallocatedAmount()
        );

        assertEquals(
                ObligationStatus.SETTLED,
                obligation.getStatus()
        );

        verify(paymentAllocationRepository)
                .saveAllAndFlush(anyList());
    }

    // =========================================================
    // INVALID PAYMENT TESTS
    // =========================================================

    @Test
    void shouldRejectAllocationForPendingPayment() {

        payment.setStatus(PaymentStatus.PENDING);

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentAllocationService.allocatePayment(paymentId)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verifyNoInteractions(premiumObligationRepository);

        verify(paymentAllocationRepository, never())
                .saveAllAndFlush(anyList());
    }

    @Test
    void shouldRejectAllocationForFailedPayment() {

        payment.setStatus(PaymentStatus.FAILED);

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentAllocationService.allocatePayment(paymentId)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verifyNoInteractions(premiumObligationRepository);

        verify(paymentAllocationRepository, never())
                .saveAllAndFlush(anyList());
    }

    @Test
    void shouldThrowExceptionWhenPaymentDoesNotExist() {

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentAllocationService.allocatePayment(paymentId)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(premiumObligationRepository);

        verify(paymentAllocationRepository, never())
                .saveAllAndFlush(anyList());
    }

    // =========================================================
    // CURRENCY VALIDATION
    // =========================================================

    @Test
    void shouldRejectAllocationWhenCurrencyDoesNotMatch() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation obligation =
                createObligation("OBL-005", "5000.00");

        obligation.setCurrency("USD");

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(new BigDecimal("5000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(obligation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentAllocationService.allocatePayment(paymentId)
        );

        assertEquals(
                HttpStatus.UNPROCESSABLE_ENTITY,
                exception.getStatusCode()
        );

        verify(paymentAllocationRepository, never())
                .saveAllAndFlush(anyList());
    }

    // =========================================================
    // REPEATED INVOCATION
    // =========================================================

    @Test
    void shouldNotAllocateAgainWhenPaymentHasNoAvailableBalance() {

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(obligationBalanceService.getAvailablePayment(payment))
                .thenReturn(BigDecimal.ZERO);

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.totalAllocatedAmount()
        );

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.unallocatedAmount()
        );

        assertTrue(response.allocations().isEmpty());

        verifyNoInteractions(premiumObligationRepository);

        verify(paymentAllocationRepository, never())
                .saveAllAndFlush(anyList());
    }

    // =========================================================
    // TEST HELPERS
    // =========================================================

    private Payment createPayment(PaymentStatus status) {

        Payment testPayment = new Payment();

        testPayment.setId(paymentId);
        testPayment.setPaymentNumber("PAY-2026-000001");
        testPayment.setPolicyPeriod(policyPeriod);
        testPayment.setAmount(new BigDecimal("10000.00"));
        testPayment.setCurrency("INR");
        testPayment.setStatus(status);

        return testPayment;
    }

    private PremiumObligation createObligation(
            String obligationNumber,
            String amount) {

        PremiumObligation obligation = new PremiumObligation();

        obligation.setId(UUID.randomUUID());
        obligation.setObligationNumber(obligationNumber);
        obligation.setPolicyPeriod(policyPeriod);
        obligation.setObligationType(ObligationType.CHARGE);
        obligation.setAmount(new BigDecimal(amount));
        obligation.setCurrency("INR");
        obligation.setStatus(ObligationStatus.OPEN);

        return obligation;
    }

    private void assertMoneyEquals(
            BigDecimal expected,
            BigDecimal actual) {

        assertEquals(
                0,
                expected.compareTo(actual),
                "Expected monetary amount " + expected
                        + " but got " + actual
        );
    }
}