package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PremiumCreditAllocationReversalResponse;
import com.company.insurance.payment.entity.CreditAllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.PremiumCreditAllocation;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PremiumCreditAllocationRepository;
import com.company.insurance.payment.repository.PremiumObligationRepository;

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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PremiumCreditAllocationReversalServiceTest {

    @Mock
    private PremiumObligationRepository premiumObligationRepository;

    @Mock
    private PremiumCreditAllocationRepository
            premiumCreditAllocationRepository;

    @Mock
    private ObligationBalanceService obligationBalanceService;

    private PremiumCreditAllocationReversalService reversalService;

    private UUID creditObligationId;
    private UUID chargeObligationId;
    private UUID originalAllocationId;
    private UUID reversalAllocationId;

    private PremiumObligation credit;
    private PremiumObligation charge;

    private PremiumCreditAllocation originalAllocation;
    private PremiumCreditAllocation savedReversal;

    @BeforeEach
    void setUp() {

        creditObligationId = UUID.randomUUID();
        chargeObligationId = UUID.randomUUID();
        originalAllocationId = UUID.randomUUID();
        reversalAllocationId = UUID.randomUUID();

        credit = createObligation(
                creditObligationId,
                ObligationType.CREDIT,
                "10000.00",
                ObligationStatus.OPEN);

        charge = createObligation(
                chargeObligationId,
                ObligationType.CHARGE,
                "10000.00",
                ObligationStatus.SETTLED);

        originalAllocation = new PremiumCreditAllocation();
        originalAllocation.setId(originalAllocationId);
        originalAllocation.setCreditObligation(credit);
        originalAllocation.setChargeObligation(charge);
        originalAllocation.setAllocatedAmount(
                new BigDecimal("10000.00"));
        originalAllocation.setAllocationType(
                CreditAllocationType.ALLOCATION);

        savedReversal = new PremiumCreditAllocation();
        savedReversal.setId(reversalAllocationId);

        reversalService =
                new PremiumCreditAllocationReversalService(
                        premiumObligationRepository,
                        premiumCreditAllocationRepository,
                        obligationBalanceService);
    }

    // =========================================================
    // SUCCESSFUL REVERSAL TESTS
    // =========================================================

    @Test
    void shouldReverseFullCreditAllocationSuccessfully() {

        stubAllocationAndLocks(List.of());
        stubSuccessfulReversal("10000.00", "10000.00");

        PremiumCreditAllocationReversalResponse response =
                reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("10000.00"));

        assertNotNull(response);

        assertEquals(originalAllocationId,
                response.originalAllocationId());

        assertEquals(reversalAllocationId,
                response.reversalAllocationId());

        assertEquals(creditObligationId,
                response.creditObligationId());

        assertEquals(chargeObligationId,
                response.chargeObligationId());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.originalAllocatedAmount());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.reversedAmount());

        assertMoneyEquals(
                BigDecimal.ZERO,
                response.remainingReversibleAmount());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.updatedAvailableCreditAmount());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.updatedOutstandingChargeAmount());

        assertEquals(ObligationStatus.OPEN, charge.getStatus());

        verifyReversalEntry();
    }

    @Test
    void shouldSupportPartialCreditAllocationReversal() {

        stubAllocationAndLocks(List.of());
        stubSuccessfulReversal("4000.00", "4000.00");

        PremiumCreditAllocationReversalResponse response =
                reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("4000.00"));

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.reversedAmount());

        assertMoneyEquals(
                new BigDecimal("6000.00"),
                response.remainingReversibleAmount());

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.updatedAvailableCreditAmount());

        assertMoneyEquals(
                new BigDecimal("4000.00"),
                response.updatedOutstandingChargeAmount());

        assertEquals(
                ObligationStatus.PARTIALLY_SETTLED,
                charge.getStatus());

        verifyReversalEntry();
    }

    @Test
    void shouldCalculateCumulativeReversalsCorrectly() {

        PremiumCreditAllocation previousReversal =
                createReversal("3000.00");

        stubAllocationAndLocks(List.of(previousReversal));
        stubSuccessfulReversal("8000.00", "8000.00");

        PremiumCreditAllocationReversalResponse response =
                reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("5000.00"));

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.originalAllocatedAmount());

        assertMoneyEquals(
                new BigDecimal("5000.00"),
                response.reversedAmount());

        assertMoneyEquals(
                new BigDecimal("2000.00"),
                response.remainingReversibleAmount());

        assertMoneyEquals(
                new BigDecimal("8000.00"),
                response.updatedAvailableCreditAmount());

        assertMoneyEquals(
                new BigDecimal("8000.00"),
                response.updatedOutstandingChargeAmount());

        verifyReversalEntry();
    }

    // =========================================================
    // INVALID REVERSAL TESTS
    // =========================================================

    @Test
    void shouldRejectReversalExceedingRemainingAmount() {

        PremiumCreditAllocation previousReversal =
                createReversal("7000.00");

        stubAllocationAndLocks(List.of(previousReversal));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("4000.00")));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(premiumCreditAllocationRepository, never())
                .saveAndFlush(any(PremiumCreditAllocation.class));

        verifyNoInteractions(obligationBalanceService);
    }

    @Test
    void shouldRejectReversalOfReversalEntry() {

        originalAllocation.setAllocationType(
                CreditAllocationType.REVERSAL);

        when(premiumCreditAllocationRepository.findById(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(premiumObligationRepository.findByIdForUpdate(
                chargeObligationId))
                .thenReturn(Optional.of(charge));

        when(premiumCreditAllocationRepository.findByIdForUpdate(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("1000.00")));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(premiumCreditAllocationRepository, never())
                .saveAndFlush(any(PremiumCreditAllocation.class));

        verifyNoInteractions(obligationBalanceService);
    }

    @Test
    void shouldThrowNotFoundWhenOriginalAllocationDoesNotExist() {

        when(premiumCreditAllocationRepository.findById(
                originalAllocationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("1000.00")));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verifyNoInteractions(obligationBalanceService);
    }

    @Test
    void shouldThrowNotFoundWhenCreditObligationDoesNotExist() {

        when(premiumCreditAllocationRepository.findById(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("1000.00")));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verify(premiumObligationRepository, never())
                .findByIdForUpdate(chargeObligationId);

        verifyNoInteractions(obligationBalanceService);
    }

    @Test
    void shouldThrowNotFoundWhenChargeObligationDoesNotExist() {

        when(premiumCreditAllocationRepository.findById(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(premiumObligationRepository.findByIdForUpdate(
                chargeObligationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("1000.00")));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verifyNoInteractions(obligationBalanceService);
    }

    // =========================================================
    // AMOUNT VALIDATION TESTS
    // =========================================================

    @Test
    void shouldRejectZeroReversalAmount() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        BigDecimal.ZERO));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(
                premiumCreditAllocationRepository,
                premiumObligationRepository,
                obligationBalanceService);
    }

    @Test
    void shouldRejectReversalWithMoreThanTwoDecimalPlaces() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("1000.123")));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(
                premiumCreditAllocationRepository,
                premiumObligationRepository,
                obligationBalanceService);
    }

    // =========================================================
    // OBLIGATION STATUS TESTS
    // =========================================================

    @Test
    void shouldPreserveCancelledChargeStatusAfterReversal() {

        charge.setStatus(ObligationStatus.CANCELLED);

        stubAllocationAndLocks(List.of());
        stubSuccessfulReversal("10000.00", "10000.00");

        PremiumCreditAllocationReversalResponse response =
                reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("10000.00"));

        assertEquals(
                ObligationStatus.CANCELLED,
                charge.getStatus());

        assertMoneyEquals(
                new BigDecimal("10000.00"),
                response.updatedOutstandingChargeAmount());

        verifyReversalEntry();
    }

    // =========================================================
    // REVERSAL ENTRY AND BALANCE VERIFICATION
    // =========================================================

    @Test
    void shouldRecalculateBothCreditAndChargeBalances() {

        stubAllocationAndLocks(List.of());
        stubSuccessfulReversal("2500.00", "2500.00");

        PremiumCreditAllocationReversalResponse response =
                reversalService.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("2500.00"));

        assertMoneyEquals(
                new BigDecimal("2500.00"),
                response.updatedAvailableCreditAmount());

        assertMoneyEquals(
                new BigDecimal("2500.00"),
                response.updatedOutstandingChargeAmount());

        verify(obligationBalanceService)
                .getAvailableCredit(credit);

        verify(obligationBalanceService)
                .getOutstandingAmount(charge);
    }

    // =========================================================
    // TEST HELPERS
    // =========================================================

    private void stubAllocationAndLocks(
            List<PremiumCreditAllocation> previousReversals) {

        when(premiumCreditAllocationRepository.findById(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(premiumObligationRepository.findByIdForUpdate(
                creditObligationId))
                .thenReturn(Optional.of(credit));

        when(premiumObligationRepository.findByIdForUpdate(
                chargeObligationId))
                .thenReturn(Optional.of(charge));

        when(premiumCreditAllocationRepository.findByIdForUpdate(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(premiumCreditAllocationRepository
                .findByReversalOfAllocationId(originalAllocationId))
                .thenReturn(previousReversals);
    }

    private void stubSuccessfulReversal(
            String updatedAvailableCredit,
            String updatedOutstandingCharge) {

        when(premiumCreditAllocationRepository.saveAndFlush(
                any(PremiumCreditAllocation.class)))
                .thenReturn(savedReversal);

        when(obligationBalanceService.getAvailableCredit(credit))
                .thenReturn(new BigDecimal(updatedAvailableCredit));

        when(obligationBalanceService.getOutstandingAmount(charge))
                .thenReturn(new BigDecimal(updatedOutstandingCharge));
    }

    private void verifyReversalEntry() {

        ArgumentCaptor<PremiumCreditAllocation> captor =
                ArgumentCaptor.forClass(
                        PremiumCreditAllocation.class);

        verify(premiumCreditAllocationRepository)
                .saveAndFlush(captor.capture());

        PremiumCreditAllocation reversal = captor.getValue();

        assertEquals(
                credit,
                reversal.getCreditObligation());

        assertEquals(
                charge,
                reversal.getChargeObligation());

        assertEquals(
                CreditAllocationType.REVERSAL,
                reversal.getAllocationType());

        assertEquals(
                originalAllocation,
                reversal.getReversalOfAllocation());
    }

    private PremiumCreditAllocation createReversal(String amount) {

        PremiumCreditAllocation reversal =
                new PremiumCreditAllocation();

        reversal.setId(UUID.randomUUID());
        reversal.setCreditObligation(credit);
        reversal.setChargeObligation(charge);
        reversal.setAllocatedAmount(new BigDecimal(amount));
        reversal.setAllocationType(CreditAllocationType.REVERSAL);
        reversal.setReversalOfAllocation(originalAllocation);

        return reversal;
    }

    private PremiumObligation createObligation(
            UUID id,
            ObligationType type,
            String amount,
            ObligationStatus status) {

        PremiumObligation obligation = new PremiumObligation();

        obligation.setId(id);
        obligation.setObligationType(type);
        obligation.setAmount(new BigDecimal(amount));
        obligation.setCurrency("INR");
        obligation.setStatus(status);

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