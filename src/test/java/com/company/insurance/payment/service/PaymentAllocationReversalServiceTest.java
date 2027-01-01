package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentAllocationReversalResponse;
import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PaymentRepository;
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
class PaymentAllocationReversalServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PremiumObligationRepository premiumObligationRepository;

    @Mock
    private PaymentAllocationRepository paymentAllocationRepository;

    @Mock
    private ObligationBalanceService obligationBalanceService;

    private PaymentAllocationReversalService service;

    private Payment payment;
    private PremiumObligation obligation;
    private PaymentAllocation originalAllocation;
    private PaymentAllocation savedReversal;

    private UUID paymentId;
    private UUID obligationId;
    private UUID originalAllocationId;
    private UUID reversalAllocationId;

    @BeforeEach
    void setUp() {

        service = new PaymentAllocationReversalService(
                paymentRepository,
                premiumObligationRepository,
                paymentAllocationRepository,
                obligationBalanceService
        );

        paymentId = UUID.randomUUID();
        obligationId = UUID.randomUUID();
        originalAllocationId = UUID.randomUUID();
        reversalAllocationId = UUID.randomUUID();

        payment = mock(Payment.class);
        obligation = mock(PremiumObligation.class);
        originalAllocation = mock(PaymentAllocation.class);
        savedReversal = mock(PaymentAllocation.class);
    }

    private void stubAllocationAndLocks(
            List<PaymentAllocation> previousReversals) {

        when(payment.getId()).thenReturn(paymentId);
        when(obligation.getId()).thenReturn(obligationId);

        when(originalAllocation.getPayment()).thenReturn(payment);
        when(originalAllocation.getPremiumObligation()).thenReturn(obligation);

        when(originalAllocation.getAllocationType())
                .thenReturn(AllocationType.ALLOCATION);

        when(originalAllocation.getReversalOfAllocation())
                .thenReturn(null);

        when(originalAllocation.getAllocatedAmount())
                .thenReturn(new BigDecimal("100.00"));

        when(paymentAllocationRepository.findById(originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(premiumObligationRepository.findByIdForUpdate(obligationId))
                .thenReturn(Optional.of(obligation));

        when(paymentAllocationRepository.findByIdForUpdate(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(paymentAllocationRepository
                .findByReversalOfAllocationId(originalAllocationId))
                .thenReturn(previousReversals);
    }

    private void stubSuccessfulReversal(
                ObligationStatus initialStatus,
                String updatedOutstandingAmount) {

        when(originalAllocation.getId())
                .thenReturn(originalAllocationId);

        when(savedReversal.getId())
                .thenReturn(reversalAllocationId);

        when(paymentAllocationRepository.saveAndFlush(
                any(PaymentAllocation.class)))
                .thenReturn(savedReversal);

        when(obligation.getStatus()).thenReturn(initialStatus);

        when(obligationBalanceService.getOutstandingAmount(obligation))
                .thenReturn(new BigDecimal(updatedOutstandingAmount));
    }

    @Test
    void shouldReverseFullAllocationSuccessfully() {

        stubAllocationAndLocks(List.of());

        stubSuccessfulReversal(
                ObligationStatus.SETTLED,
                "100.00"
        );

        when(obligation.getAmount())
                .thenReturn(new BigDecimal("100.00"));

        PaymentAllocationReversalResponse response =
                service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("100.00")
                );

        assertNotNull(response);

        assertEquals(originalAllocationId, response.originalAllocationId());
        assertEquals(reversalAllocationId, response.reversalAllocationId());
        assertEquals(paymentId, response.paymentId());
        assertEquals(obligationId, response.premiumObligationId());

        assertMoneyEquals("100.00", response.originalAllocatedAmount());
        assertMoneyEquals("100.00", response.reversedAmount());
        assertMoneyEquals("0.00", response.remainingReversibleAmount());
        assertMoneyEquals("100.00", response.updatedOutstandingAmount());

        ArgumentCaptor<PaymentAllocation> captor =
                ArgumentCaptor.forClass(PaymentAllocation.class);

        verify(paymentAllocationRepository).saveAndFlush(captor.capture());

        PaymentAllocation reversal = captor.getValue();

        assertEquals(AllocationType.REVERSAL, reversal.getAllocationType());
        assertMoneyEquals("100.00", reversal.getAllocatedAmount());
        assertEquals(originalAllocation, reversal.getReversalOfAllocation());

        verify(obligation).setStatus(ObligationStatus.OPEN);
    }

    @Test
    void shouldSupportPartialReversal() {

        stubAllocationAndLocks(List.of());

        stubSuccessfulReversal(
                ObligationStatus.SETTLED,
                "60.00"
        );

        when(obligation.getAmount())
                .thenReturn(new BigDecimal("100.00"));

        PaymentAllocationReversalResponse response =
                service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("40.00")
                );

        assertMoneyEquals("40.00", response.reversedAmount());
        assertMoneyEquals("60.00", response.remainingReversibleAmount());
        assertMoneyEquals("60.00", response.updatedOutstandingAmount());

        verify(obligation).setStatus(
                ObligationStatus.PARTIALLY_SETTLED);
    }

    @Test
    void shouldCalculateCumulativeReversalsCorrectly() {

        PaymentAllocation previousReversal = mock(PaymentAllocation.class);

        when(previousReversal.getAllocationType())
                .thenReturn(AllocationType.REVERSAL);

        when(previousReversal.getAllocatedAmount())
                .thenReturn(new BigDecimal("30.00"));

        stubAllocationAndLocks(List.of(previousReversal));

        stubSuccessfulReversal(
                ObligationStatus.SETTLED,
                "50.00"
        );

        when(obligation.getAmount())
                .thenReturn(new BigDecimal("100.00"));

        PaymentAllocationReversalResponse response =
                service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("20.00")
                );

        assertMoneyEquals("20.00", response.reversedAmount());
        assertMoneyEquals("50.00", response.remainingReversibleAmount());

        verify(paymentAllocationRepository).saveAndFlush(
                any(PaymentAllocation.class));
    }

    @Test
    void shouldRejectReversalExceedingRemainingAmount() {

        PaymentAllocation previousReversal = mock(PaymentAllocation.class);

        when(previousReversal.getAllocationType())
                .thenReturn(AllocationType.REVERSAL);

        when(previousReversal.getAllocatedAmount())
                .thenReturn(new BigDecimal("70.00"));

        stubAllocationAndLocks(List.of(previousReversal));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("40.00")
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(paymentAllocationRepository, never())
                .saveAndFlush(any(PaymentAllocation.class));
    }

    @Test
    void shouldRejectReversalOfReversalEntry() {

        when(payment.getId()).thenReturn(paymentId);
        when(obligation.getId()).thenReturn(obligationId);

        when(originalAllocation.getPayment()).thenReturn(payment);
        when(originalAllocation.getPremiumObligation()).thenReturn(obligation);

        when(paymentAllocationRepository.findById(originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        when(premiumObligationRepository.findByIdForUpdate(obligationId))
                .thenReturn(Optional.of(obligation));

        when(paymentAllocationRepository.findByIdForUpdate(
                originalAllocationId))
                .thenReturn(Optional.of(originalAllocation));

        when(originalAllocation.getAllocationType())
                .thenReturn(AllocationType.REVERSAL);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("10.00")
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(paymentAllocationRepository, never())
                .saveAndFlush(any(PaymentAllocation.class));
    }

    @Test
    void shouldThrowNotFoundWhenOriginalAllocationDoesNotExist() {

        when(paymentAllocationRepository.findById(originalAllocationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("10.00")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(premiumObligationRepository);
    }

    @Test
    void shouldRejectZeroReversalAmount() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reverseAllocation(
                        originalAllocationId,
                        BigDecimal.ZERO
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(paymentAllocationRepository);
    }

    @Test
    void shouldRejectReversalWithMoreThanTwoDecimalPlaces() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reverseAllocation(
                        originalAllocationId,
                        new BigDecimal("10.123")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(paymentAllocationRepository);
    }

    @Test
    void shouldPreserveCancelledObligationStatusAfterReversal() {

        stubAllocationAndLocks(List.of());

        stubSuccessfulReversal(
                ObligationStatus.CANCELLED,
                "100.00"
        );

        service.reverseAllocation(
                originalAllocationId,
                new BigDecimal("100.00")
        );

        verify(obligation, never())
                .setStatus(any(ObligationStatus.class));
    }

    private void assertMoneyEquals(
            String expected,
            BigDecimal actual) {

        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Expected " + expected + " but received " + actual
        );
    }
}