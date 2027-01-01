package com.company.insurance.payment.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.payment.dto.PaymentAllocationDetailResponse;
import com.company.insurance.payment.dto.PaymentAllocationResponse;
import com.company.insurance.payment.dto.PaymentResponse;
import com.company.insurance.payment.exception.PaymentPolicyPeriodNotFoundException;
import com.company.insurance.payment.service.IdempotentPaymentService;
import com.company.insurance.payment.service.PaymentAllocationReversalService;
import com.company.insurance.payment.service.PaymentAllocationService;
import com.company.insurance.payment.service.PaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private IdempotentPaymentService idempotentPaymentService;

    @Mock
    private PaymentAllocationService paymentAllocationService;

    @Mock
    private PaymentAllocationReversalService
            paymentAllocationReversalService;

    @InjectMocks
    private PaymentController paymentController;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    private UUID policyPeriodId;
    private UUID paymentId;
    private UUID obligationId;
    private UUID allocationId;

    @BeforeEach
    void setUp() {

        policyPeriodId = UUID.randomUUID();
        paymentId = UUID.randomUUID();
        obligationId = UUID.randomUUID();
        allocationId = UUID.randomUUID();

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(paymentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // =========================================================
    // MANUAL PAYMENT RECORDING TESTS
    // =========================================================

    @Test
    void shouldReturnCreatedWhenPaymentIsRecorded() throws Exception {

        PaymentResponse response = new PaymentResponse();
        response.setId(paymentId);
        response.setPaymentNumber("PAY-2026-000001");
        response.setPolicyPeriodId(policyPeriodId);
        response.setCollectionSource("MANUAL");
        response.setPaymentMethod("UPI");
        response.setAmount(new BigDecimal("15000.00"));
        response.setCurrency("INR");
        response.setStatus("INITIATED");

        when(paymentService.recordManualPayment(any()))
                .thenReturn(response);

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI",
                  "amount": 15000.00,
                  "externalReference": "UPI-TXN-001",
                  "remarks": "Initial premium payment"
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/payments/" + paymentId))
                .andExpect(jsonPath("$.paymentNumber")
                        .value("PAY-2026-000001"))
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.collectionSource").value("MANUAL"))
                .andExpect(jsonPath("$.amount").value(15000.00));

        verify(paymentService).recordManualPayment(any());
        verifyNoInteractions(idempotentPaymentService);
    }

    @Test
    void shouldUseIdempotentServiceWhenIdempotencyKeyIsProvided()
            throws Exception {

        PaymentResponse response = new PaymentResponse();
        response.setId(paymentId);
        response.setPaymentNumber("PAY-2027-000001");
        response.setPolicyPeriodId(policyPeriodId);
        response.setCollectionSource("MANUAL");
        response.setPaymentMethod("UPI");
        response.setAmount(new BigDecimal("15000.00"));
        response.setCurrency("INR");
        response.setStatus("INITIATED");

        when(idempotentPaymentService.recordManualPayment(
                any(), eq("PAY-2027-001")))
                .thenReturn(response);

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI",
                  "amount": 15000.00,
                  "externalReference": "UPI-TXN-001",
                  "remarks": "Initial premium payment"
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .header("Idempotency-Key", "PAY-2027-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/payments/" + paymentId))
                .andExpect(jsonPath("$.paymentNumber")
                        .value("PAY-2027-000001"))
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.collectionSource").value("MANUAL"))
                .andExpect(jsonPath("$.amount").value(15000.00));

        verify(idempotentPaymentService)
                .recordManualPayment(any(), eq("PAY-2027-001"));

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPolicyPeriodIdIsMissing()
            throws Exception {

        String requestJson = """
                {
                  "paymentMethod": "UPI",
                  "amount": 15000.00
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPaymentMethodIsMissing()
            throws Exception {

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "amount": 15000.00
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnBadRequestWhenAmountIsMissing() throws Exception {

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI"
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnBadRequestWhenAmountIsZero() throws Exception {

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI",
                  "amount": 0
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnBadRequestWhenAmountHasTooManyDecimalPlaces()
            throws Exception {

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI",
                  "amount": 15000.123
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPaymentMethodIsInvalid()
            throws Exception {

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "CRYPTO",
                  "amount": 15000.00
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService, idempotentPaymentService);
    }

    @Test
    void shouldReturnNotFoundWhenPolicyPeriodDoesNotExist()
            throws Exception {

        when(paymentService.recordManualPayment(any()))
                .thenThrow(
                        new PaymentPolicyPeriodNotFoundException(policyPeriodId));

        String requestJson = """
                {
                  "policyPeriodId": "%s",
                  "paymentMethod": "UPI",
                  "amount": 15000.00
                }
                """.formatted(policyPeriodId);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound());

        verify(paymentService).recordManualPayment(any());
        verifyNoInteractions(idempotentPaymentService);
    }

    // =========================================================
    // PAYMENT COLLECTION RESULT TESTS
    // =========================================================

    @Test
    void shouldReturnOkWhenCollectionResultIsProcessed()
            throws Exception {

        PaymentResponse response = new PaymentResponse();
        response.setId(paymentId);
        response.setPaymentNumber("PAY-2026-000001");
        response.setPolicyPeriodId(policyPeriodId);
        response.setCollectionSource("MANUAL");
        response.setPaymentMethod("UPI");
        response.setAmount(new BigDecimal("15000.00"));
        response.setCurrency("INR");
        response.setStatus("SUCCEEDED");

        when(paymentService.processCollectionResult(
                eq(paymentId), any()))
                .thenReturn(response);

        String requestJson = """
                {
                  "status": "SUCCEEDED",
                  "remarks": "Payment successfully collected"
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/collection-result",
                        paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId.toString()))
                .andExpect(jsonPath("$.paymentNumber")
                        .value("PAY-2026-000001"))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"));

        verify(paymentService).processCollectionResult(
                eq(paymentId), any());
    }

    @Test
    void shouldReturnBadRequestWhenCollectionStatusIsMissing()
            throws Exception {

        String requestJson = """
                {
                  "remarks": "Payment result received"
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/collection-result",
                        paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnBadRequestWhenCollectionStatusIsInvalid()
            throws Exception {

        String requestJson = """
                {
                  "status": "COMPLETED",
                  "remarks": "Invalid collection result"
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/collection-result",
                        paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPaymentIdIsInvalid()
            throws Exception {

        String requestJson = """
                {
                  "status": "SUCCEEDED",
                  "remarks": "Payment collected"
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/collection-result",
                        "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnOkWhenCollectionResultHasNoRemarks()
            throws Exception {

        PaymentResponse response = new PaymentResponse();
        response.setId(paymentId);
        response.setPaymentNumber("PAY-2026-000002");
        response.setPolicyPeriodId(policyPeriodId);
        response.setCollectionSource("MANUAL");
        response.setPaymentMethod("CASH");
        response.setAmount(new BigDecimal("500.00"));
        response.setCurrency("INR");
        response.setStatus("FAILED");

        when(paymentService.processCollectionResult(
                eq(paymentId), any()))
                .thenReturn(response);

        String requestJson = """
                {
                  "status": "FAILED"
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/collection-result",
                        paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));

        verify(paymentService).processCollectionResult(
                eq(paymentId), any());
    }

    // =========================================================
    // PAYMENT ALLOCATION TESTS
    // =========================================================

    @Test
    void shouldReturnOkWhenPaymentIsAllocatedSuccessfully()
            throws Exception {

        PaymentAllocationDetailResponse detail =
                new PaymentAllocationDetailResponse(
                        obligationId,
                        "OBL-2026-000001",
                        new BigDecimal("10000.00"));

        PaymentAllocationResponse response =
                new PaymentAllocationResponse(
                        paymentId,
                        "PAY-2026-000001",
                        new BigDecimal("10000.00"),
                        new BigDecimal("5000.00"),
                        List.of(detail));

        when(paymentAllocationService.allocatePayment(paymentId))
                .thenReturn(response);

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/allocate",
                        paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId")
                        .value(paymentId.toString()))
                .andExpect(jsonPath("$.paymentNumber")
                        .value("PAY-2026-000001"))
                .andExpect(jsonPath("$.totalAllocatedAmount")
                        .value(10000.00))
                .andExpect(jsonPath("$.unallocatedAmount")
                        .value(5000.00))
                .andExpect(jsonPath("$.allocations[0].obligationId")
                        .value(obligationId.toString()))
                .andExpect(jsonPath("$.allocations[0].obligationNumber")
                        .value("OBL-2026-000001"))
                .andExpect(jsonPath("$.allocations[0].allocatedAmount")
                        .value(10000.00));

        verify(paymentAllocationService).allocatePayment(paymentId);
    }

    @Test
    void shouldReturnConflictWhenPaymentCannotBeAllocated()
            throws Exception {

        when(paymentAllocationService.allocatePayment(paymentId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only successful payments can be allocated"));

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/allocate",
                        paymentId))
                .andExpect(status().isConflict());

        verify(paymentAllocationService).allocatePayment(paymentId);
    }

    @Test
    void shouldReturnBadRequestWhenAllocationPaymentIdIsInvalid()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/payments/{paymentId}/allocate",
                        "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentAllocationService);
    }

    // =========================================================
    // PAYMENT ALLOCATION REVERSAL TESTS
    // =========================================================

    @Test
    void shouldReturnOkWhenPaymentAllocationIsReversedSuccessfully()
            throws Exception {

        String requestJson = """
                {
                  "reversalAmount": 2500.00
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk());

        verify(paymentAllocationReversalService)
                .reverseAllocation(
                        eq(allocationId),
                        eq(new BigDecimal("2500.00")));
    }

    @Test
    void shouldReturnConflictWhenReversalExceedsRemainingAmount()
            throws Exception {

        when(paymentAllocationReversalService.reverseAllocation(
                eq(allocationId),
                any(BigDecimal.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Reversal amount exceeds remaining reversible amount"));

        String requestJson = """
                {
                  "reversalAmount": 15000.00
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isConflict());

        verify(paymentAllocationReversalService)
                .reverseAllocation(
                        eq(allocationId),
                        eq(new BigDecimal("15000.00")));
    }

    @Test
    void shouldReturnBadRequestWhenReversalAmountIsZero()
            throws Exception {

        String requestJson = """
                {
                  "reversalAmount": 0
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentAllocationReversalService);
    }

    @Test
    void shouldReturnBadRequestWhenAllocationIdIsInvalid()
            throws Exception {

        String requestJson = """
                {
                  "reversalAmount": 2500.00
                }
                """;

        mockMvc.perform(post(
                        "/api/v1/payments/allocations/{allocationId}/reversal",
                        "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentAllocationReversalService);
    }
}