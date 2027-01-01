package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentCollectionResultRequest;
import com.company.insurance.payment.dto.PaymentRequest;
import com.company.insurance.payment.dto.PaymentResponse;
import com.company.insurance.payment.entity.*;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PaymentStatusHistoryRepository;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.repository.PolicyPeriodRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentStatusHistoryRepository paymentStatusHistoryRepository;

    @Mock
    private PolicyPeriodRepository policyPeriodRepository;

    @InjectMocks
    private PaymentService paymentService;

    private UUID policyPeriodId;
    private PolicyPeriod policyPeriod;
    private PaymentRequest request;

    @BeforeEach
    void setUp() {

        policyPeriodId = UUID.randomUUID();
        policyPeriod = mock(PolicyPeriod.class);

        request = new PaymentRequest(
                policyPeriodId,
                PaymentMethod.UPI,
                new BigDecimal("15000.00"),
                "UPI-TXN-001",
                "Initial premium payment"
        );
    }

    // =========================================================
    // MANUAL PAYMENT RECORDING TESTS
    // =========================================================

    @Test
    void shouldRecordManualPaymentSuccessfully() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        when(policyPeriodRepository.findById(policyPeriodId))
                .thenReturn(Optional.of(policyPeriod));

        when(paymentRepository.getNextPaymentNumberSequence())
                .thenReturn(42L);

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response =
                paymentService.recordManualPayment(request);

        assertNotNull(response);

        assertEquals(
                "PAY-" + java.time.LocalDate.now().getYear() + "-000042",
                response.getPaymentNumber()
        );

        assertEquals(policyPeriodId, response.getPolicyPeriodId());
        assertEquals("MANUAL", response.getCollectionSource());
        assertEquals("UPI", response.getPaymentMethod());
        assertEquals(new BigDecimal("15000.00"), response.getAmount());
        assertEquals("INR", response.getCurrency());
        assertEquals("INITIATED", response.getStatus());
        assertEquals("UPI-TXN-001", response.getExternalReference());

        verify(paymentRepository).saveAndFlush(any(Payment.class));
        verify(paymentStatusHistoryRepository).save(any(PaymentStatusHistory.class));
    }

    @Test
    void shouldGeneratePaymentNumberUsingDatabaseSequence() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        when(policyPeriodRepository.findById(policyPeriodId))
                .thenReturn(Optional.of(policyPeriod));

        when(paymentRepository.getNextPaymentNumberSequence())
                .thenReturn(123L);

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.recordManualPayment(request);

        ArgumentCaptor<Payment> captor =
                ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository).saveAndFlush(captor.capture());

        String expectedNumber =
                "PAY-" + java.time.LocalDate.now().getYear() + "-000123";

        assertEquals(expectedNumber, captor.getValue().getPaymentNumber());
    }

    @Test
    void shouldCreateInitialPaymentStatusHistory() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        when(policyPeriodRepository.findById(policyPeriodId))
                .thenReturn(Optional.of(policyPeriod));

        when(paymentRepository.getNextPaymentNumberSequence())
                .thenReturn(1L);

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.recordManualPayment(request);

        ArgumentCaptor<PaymentStatusHistory> captor =
                ArgumentCaptor.forClass(PaymentStatusHistory.class);

        verify(paymentStatusHistoryRepository).save(captor.capture());

        PaymentStatusHistory history = captor.getValue();

        assertNotNull(history.getPayment());
        assertNull(history.getPreviousStatus());
        assertEquals(PaymentStatus.INITIATED, history.getNewStatus());
        assertEquals("SYSTEM", history.getChangedBy());
        assertEquals("Initial premium payment", history.getRemarks());
    }

    @Test
    void shouldUseDefaultRemarksWhenRemarksAreNotProvided() {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PaymentRequest requestWithoutRemarks = new PaymentRequest(
                policyPeriodId,
                PaymentMethod.CASH,
                new BigDecimal("500.00"),
                null,
                null
        );

        when(policyPeriodRepository.findById(policyPeriodId))
                .thenReturn(Optional.of(policyPeriod));

        when(paymentRepository.getNextPaymentNumberSequence())
                .thenReturn(2L);

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.recordManualPayment(requestWithoutRemarks);

        ArgumentCaptor<PaymentStatusHistory> captor =
                ArgumentCaptor.forClass(PaymentStatusHistory.class);

        verify(paymentStatusHistoryRepository).save(captor.capture());

        assertEquals(
                "Manual payment recorded",
                captor.getValue().getRemarks()
        );
    }

    @Test
    void shouldThrowExceptionWhenPolicyPeriodDoesNotExist() {

        when(policyPeriodRepository.findById(policyPeriodId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.recordManualPayment(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(paymentRepository, never()).getNextPaymentNumberSequence();

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }

    // =========================================================
    // PAYMENT COLLECTION RESULT TESTS
    // =========================================================

    @Test
    void shouldMoveInitiatedPaymentToPending() {

        Payment payment = createPayment(PaymentStatus.INITIATED);

        PaymentResponse response =
                processResult(payment, PaymentStatus.PENDING);

        assertEquals("PENDING", response.getStatus());

        verify(paymentRepository).saveAndFlush(payment);

        verifyStatusHistory(
                payment,
                PaymentStatus.INITIATED,
                PaymentStatus.PENDING
        );
    }

    @Test
    void shouldMoveInitiatedPaymentToSucceeded() {

        Payment payment = createPayment(PaymentStatus.INITIATED);

        PaymentResponse response =
                processResult(payment, PaymentStatus.SUCCEEDED);

        assertEquals("SUCCEEDED", response.getStatus());
        assertNotNull(payment.getReceivedAt());

        verify(paymentRepository).saveAndFlush(payment);

        verifyStatusHistory(
                payment,
                PaymentStatus.INITIATED,
                PaymentStatus.SUCCEEDED
        );
    }

    @Test
    void shouldMoveInitiatedPaymentToFailed() {

        Payment payment = createPayment(PaymentStatus.INITIATED);

        PaymentResponse response =
                processResult(payment, PaymentStatus.FAILED);

        assertEquals("FAILED", response.getStatus());
        assertNull(payment.getReceivedAt());

        verify(paymentRepository).saveAndFlush(payment);

        verifyStatusHistory(
                payment,
                PaymentStatus.INITIATED,
                PaymentStatus.FAILED
        );
    }

    @Test
    void shouldMovePendingPaymentToSucceeded() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        PaymentResponse response =
                processResult(payment, PaymentStatus.SUCCEEDED);

        assertEquals("SUCCEEDED", response.getStatus());
        assertNotNull(payment.getReceivedAt());

        verifyStatusHistory(
                payment,
                PaymentStatus.PENDING,
                PaymentStatus.SUCCEEDED
        );
    }

    @Test
    void shouldMovePendingPaymentToFailed() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        PaymentResponse response =
                processResult(payment, PaymentStatus.FAILED);

        assertEquals("FAILED", response.getStatus());

        verifyStatusHistory(
                payment,
                PaymentStatus.PENDING,
                PaymentStatus.FAILED
        );
    }

    // =========================================================
    // DUPLICATE RESULT TESTS
    // =========================================================

    @Test
    void shouldNotCreateDuplicateHistoryForRepeatedSuccess() {

        Payment payment = createPayment(PaymentStatus.SUCCEEDED);

        PaymentResponse response =
                processResult(payment, PaymentStatus.SUCCEEDED);

        assertEquals("SUCCEEDED", response.getStatus());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }

    @Test
    void shouldNotCreateDuplicateHistoryForRepeatedFailure() {

        Payment payment = createPayment(PaymentStatus.FAILED);

        PaymentResponse response =
                processResult(payment, PaymentStatus.FAILED);

        assertEquals("FAILED", response.getStatus());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }

    // =========================================================
    // INVALID TRANSITION TESTS
    // =========================================================

    @Test
    void shouldRejectSucceededToFailedTransition() {

        Payment payment = createPayment(PaymentStatus.SUCCEEDED);

        assertInvalidTransition(payment, PaymentStatus.FAILED);
    }

    @Test
    void shouldRejectFailedToSucceededTransition() {

        Payment payment = createPayment(PaymentStatus.FAILED);

        assertInvalidTransition(payment, PaymentStatus.SUCCEEDED);
    }

    @Test
    void shouldRejectCancelledToSucceededTransition() {

        Payment payment = createPayment(PaymentStatus.CANCELLED);

        assertInvalidTransition(payment, PaymentStatus.SUCCEEDED);
    }

    @Test
    void shouldRejectCancelledAsCollectionResult() {

        Payment payment = createPayment(PaymentStatus.INITIATED);

        UUID paymentId = payment.getId();

        PaymentCollectionResultRequest request =
                createCollectionRequest(PaymentStatus.CANCELLED);

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.processCollectionResult(
                        paymentId,
                        request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }

    // =========================================================
    // MISSING PAYMENT TEST
    // =========================================================

    @Test
    void shouldThrowExceptionWhenPaymentDoesNotExist() {

        UUID paymentId = UUID.randomUUID();

        PaymentCollectionResultRequest request =
                createCollectionRequest(PaymentStatus.SUCCEEDED);

        when(paymentRepository.findByIdForUpdate(paymentId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.processCollectionResult(
                        paymentId,
                        request
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }

    // =========================================================
    // TEST HELPER METHODS
    // =========================================================

    private Payment createPayment(PaymentStatus status) {

        Payment payment = new Payment();

        payment.setId(UUID.randomUUID());
        payment.setPaymentNumber("PAY-2026-000001");
        payment.setPolicyPeriod(policyPeriod);
        payment.setCollectionSource(PaymentCollectionSource.MANUAL);
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setAmount(new BigDecimal("15000.00"));
        payment.setCurrency("INR");
        payment.setStatus(status);

        return payment;
    }

    private PaymentResponse processResult(
            Payment payment,
            PaymentStatus requestedStatus
    ) {

        when(policyPeriod.getId()).thenReturn(policyPeriodId);

        PaymentCollectionResultRequest request =
                createCollectionRequest(requestedStatus);

        when(paymentRepository.findByIdForUpdate(payment.getId()))
                .thenReturn(Optional.of(payment));

        return paymentService.processCollectionResult(
                payment.getId(),
                request
        );
    }

    private PaymentCollectionResultRequest createCollectionRequest(
            PaymentStatus status
    ) {

        PaymentCollectionResultRequest request =
                new PaymentCollectionResultRequest();

        request.setStatus(status);
        request.setRemarks("Collection test");

        return request;
    }

    private void verifyStatusHistory(
            Payment payment,
            PaymentStatus previousStatus,
            PaymentStatus newStatus
    ) {

        ArgumentCaptor<PaymentStatusHistory> captor =
                ArgumentCaptor.forClass(PaymentStatusHistory.class);

        verify(paymentStatusHistoryRepository).save(captor.capture());

        PaymentStatusHistory history = captor.getValue();

        assertEquals(payment, history.getPayment());
        assertEquals(previousStatus, history.getPreviousStatus());
        assertEquals(newStatus, history.getNewStatus());
        assertEquals("SYSTEM", history.getChangedBy());
        assertEquals("Collection test", history.getRemarks());
    }

    private void assertInvalidTransition(
            Payment payment,
            PaymentStatus requestedStatus
    ) {

        PaymentCollectionResultRequest request =
                createCollectionRequest(requestedStatus);

        when(paymentRepository.findByIdForUpdate(payment.getId()))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.processCollectionResult(
                        payment.getId(),
                        request
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verify(paymentStatusHistoryRepository, never())
                .save(any(PaymentStatusHistory.class));
    }
}