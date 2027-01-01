package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PremiumCreditAllocationResponse;
import com.company.insurance.payment.entity.CreditAllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.PremiumCreditAllocation;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PremiumCreditAllocationRepository;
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
class PremiumCreditAllocationServiceTest {

    @Mock
    private PremiumObligationRepository premiumObligationRepository;

    @Mock
    private PremiumCreditAllocationRepository premiumCreditAllocationRepository;

    @Mock
    private ObligationBalanceService obligationBalanceService;

    private PremiumCreditAllocationService premiumCreditAllocationService;

    private UUID creditObligationId;
    private UUID policyPeriodId;

    private PremiumObligation credit;
    private PolicyPeriod policyPeriod;

    @BeforeEach
    void setUp() {

        creditObligationId = UUID.randomUUID();
        policyPeriodId = UUID.randomUUID();

        policyPeriod = mock(PolicyPeriod.class);

        credit = createCredit("CRD-001", "10000.00");

        premiumCreditAllocationService =
                new PremiumCreditAllocationService(
                        premiumObligationRepository,
                        premiumCreditAllocationRepository,
                        obligationBalanceService);
    }

    // =========================================================
    // SUCCESSFUL ALLOCATION TESTS
    // =========================================================

    @Test
    void shouldAllocateCreditSuccessfully() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation charge =
                createCharge("OBL-001", "10000.00");

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("10000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(charge));

        when(obligationBalanceService.getOutstandingAmount(charge))
                .thenReturn(
                        new BigDecimal("10000.00"),
                        BigDecimal.ZERO);

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        assertNotNull(response);

        assertEquals(creditObligationId, response.creditObligationId());
        assertEquals("CRD-001", response.creditObligationNumber());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.totalAllocatedAmount());

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.remainingCreditAmount());

        assertEquals(1, response.allocations().size());

        assertEquals(
                ObligationStatus.SETTLED,
                charge.getStatus());

        ArgumentCaptor<PremiumCreditAllocation> captor =
                ArgumentCaptor.forClass(PremiumCreditAllocation.class);

        verify(premiumCreditAllocationRepository)
                .save(captor.capture());

        PremiumCreditAllocation allocation = captor.getValue();

        assertEquals(credit, allocation.getCreditObligation());
        assertEquals(charge, allocation.getChargeObligation());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                allocation.getAllocatedAmount());

        assertEquals(
                CreditAllocationType.ALLOCATION,
                allocation.getAllocationType());

        verify(premiumCreditAllocationRepository).flush();
    }

    @Test
    void shouldAllocateCreditUsingFifoOrder() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation oldest =
                createCharge("OBL-001", "5000.00");

        PremiumObligation newest =
                createCharge("OBL-002", "5000.00");

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("7000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(oldest, newest));

        when(obligationBalanceService.getOutstandingAmount(oldest))
                .thenReturn(
                        new BigDecimal("5000.00"),
                        BigDecimal.ZERO);

        when(obligationBalanceService.getOutstandingAmount(newest))
                .thenReturn(
                        new BigDecimal("5000.00"),
                        new BigDecimal("3000.00"));

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        assertMoneyEquals(
                new BigDecimal("7000.00"),
                response.totalAllocatedAmount());

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.remainingCreditAmount());

        assertEquals(
                ObligationStatus.SETTLED,
                oldest.getStatus());

        assertEquals(
                ObligationStatus.PARTIALLY_SETTLED,
                newest.getStatus());

        ArgumentCaptor<PremiumCreditAllocation> captor =
                ArgumentCaptor.forClass(PremiumCreditAllocation.class);

        verify(premiumCreditAllocationRepository, times(2))
                .save(captor.capture());

        List<PremiumCreditAllocation> allocations =
                captor.getAllValues();

        assertEquals(oldest, allocations.get(0).getChargeObligation());

        assertMoneyEquals(
                new BigDecimal("5000.00"),
                allocations.get(0).getAllocatedAmount());

        assertEquals(newest, allocations.get(1).getChargeObligation());

        assertMoneyEquals(
                new BigDecimal("2000.00"),
                allocations.get(1).getAllocatedAmount());
    }

    // =========================================================
    // PARTIAL AND EXCESS CREDIT TESTS
    // =========================================================

    @Test
    void shouldSupportPartialCreditAllocation() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation charge =
                createCharge("OBL-003", "10000.00");

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("4000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(charge));

        when(obligationBalanceService.getOutstandingAmount(charge))
                .thenReturn(
                        new BigDecimal("10000.00"),
                        new BigDecimal("6000.00"));

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.totalAllocatedAmount());

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.remainingCreditAmount());

        assertEquals(
                ObligationStatus.PARTIALLY_SETTLED,
                charge.getStatus());

        verify(premiumCreditAllocationRepository)
                .save(any(PremiumCreditAllocation.class));
    }

    @Test
    void shouldLeaveExcessCreditAvailable() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation charge =
                createCharge("OBL-004", "6000.00");

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("10000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(charge));

        when(obligationBalanceService.getOutstandingAmount(charge))
                .thenReturn(
                        new BigDecimal("6000.00"),
                        BigDecimal.ZERO);

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        assertMoneyEquals(
                new BigDecimal("6000.00"),
                response.totalAllocatedAmount());

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.remainingCreditAmount());

        assertEquals(
                ObligationStatus.SETTLED,
                charge.getStatus());

        verify(premiumCreditAllocationRepository)
                .save(any(PremiumCreditAllocation.class));
    }

    @Test
    void shouldRetainCreditWhenNoEligibleChargesExist() {

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("10000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of());

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.totalAllocatedAmount());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.remainingCreditAmount());

        assertTrue(response.allocations().isEmpty());

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    // =========================================================
    // INVALID CREDIT TESTS
    // =========================================================

    @Test
    void shouldRejectAllocationWhenObligationIsNotCredit() {

        credit.setObligationType(ObligationType.CHARGE);

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> premiumCreditAllocationService.allocateCredit(
                        creditObligationId));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(obligationBalanceService);

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    @Test
    void shouldRejectAllocationWhenCreditIsCancelled() {

        credit.setStatus(ObligationStatus.CANCELLED);

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> premiumCreditAllocationService.allocateCredit(
                        creditObligationId));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verifyNoInteractions(obligationBalanceService);

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    @Test
    void shouldThrowExceptionWhenCreditDoesNotExist() {

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> premiumCreditAllocationService.allocateCredit(
                        creditObligationId));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verifyNoInteractions(obligationBalanceService);

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    // =========================================================
    // CURRENCY AND POLICY PERIOD VALIDATION
    // =========================================================

    @Test
    void shouldRejectAllocationWhenCurrencyDoesNotMatch() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PremiumObligation charge =
                createCharge("OBL-005", "5000.00");

        charge.setCurrency("USD");

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("5000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(charge));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> premiumCreditAllocationService.allocateCredit(
                        creditObligationId));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    @Test
    void shouldRejectAllocationWhenPolicyPeriodsDoNotMatch() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PolicyPeriod anotherPolicyPeriod = mock(PolicyPeriod.class);

        when(anotherPolicyPeriod.getId())
                .thenReturn(UUID.randomUUID());

        PremiumObligation charge =
                createCharge("OBL-006", "5000.00");

        charge.setPolicyPeriod(anotherPolicyPeriod);

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal("5000.00"));

        when(premiumObligationRepository.findObligationsForUpdate(
                eq(policyPeriodId),
                eq(ObligationType.CHARGE),
                anyList()))
                .thenReturn(List.of(charge));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> premiumCreditAllocationService.allocateCredit(
                        creditObligationId));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(premiumCreditAllocationRepository, never())
                .save(any(PremiumCreditAllocation.class));
    }

    // =========================================================
    // TEST HELPERS
    // =========================================================

    private PremiumObligation createCredit(
            String obligationNumber,
            String amount) {

        PremiumObligation obligation = new PremiumObligation();

        obligation.setId(creditObligationId);
        obligation.setObligationNumber(obligationNumber);
        obligation.setPolicyPeriod(policyPeriod);
        obligation.setObligationType(ObligationType.CREDIT);
        obligation.setAmount(new BigDecimal(amount));
        obligation.setCurrency("INR");
        obligation.setStatus(ObligationStatus.OPEN);

        return obligation;
    }

    private PremiumObligation createCharge(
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
                        + " but got " + actual);
    }
}