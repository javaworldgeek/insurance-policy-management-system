package com.company.insurance.policy.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.policy.dto.CancellationRequest;
import com.company.insurance.policy.dto.OosRequest;
import com.company.insurance.policy.dto.PolicyTransactionResponse;
import com.company.insurance.policy.dto.ReinstatementRequest;
import com.company.insurance.policy.service.PolicyService;
import com.company.insurance.policy.service.PolicyTransactionService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PolicyController.class)
@Import(GlobalExceptionHandler.class)
class PolicyControllerTest {

    private static final String BASE_URL = "/api/v1/policies";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PolicyService policyService;

    @MockitoBean
    private PolicyTransactionService policyTransactionService;

    // 1. Cancellation successfully processed - HTTP 201

    @Test
    void shouldProcessCancellationSuccessfully() throws Exception {

        UUID policyId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();

        PolicyTransactionResponse response =
                new PolicyTransactionResponse(
                        transactionId,
                        "CAN-TEST-001",
                        policyId,
                        "CANCELLATION",
                        "COMPLETED",
                        LocalDate.of(2027, 6, 30),
                        LocalDate.of(2026, 12, 22),
                        "Customer requested cancellation",
                        periodId,
                        periodId,
                        LocalDateTime.of(2026, 12, 22, 10, 0)
                );

        when(policyTransactionService.processCancellation(
                eq(policyId),
                any(CancellationRequest.class)
        )).thenReturn(response);

        String requestJson = """
                {
                    "effectiveDate": "2027-06-30",
                    "reason": "Customer requested cancellation"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/cancellation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(transactionId.toString()))
                .andExpect(jsonPath("$.transactionNumber")
                        .value("CAN-TEST-001"))
                .andExpect(jsonPath("$.policyId")
                        .value(policyId.toString()))
                .andExpect(jsonPath("$.transactionType")
                        .value("CANCELLATION"))
                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.effectiveDate")
                        .value("2027-06-30"))
                .andExpect(jsonPath("$.reason")
                        .value("Customer requested cancellation"))
                .andExpect(jsonPath("$.sourcePeriodId")
                        .value(periodId.toString()))
                .andExpect(jsonPath("$.resultingPeriodId")
                        .value(periodId.toString()));

        verify(policyTransactionService).processCancellation(
                eq(policyId),
                any(CancellationRequest.class)
        );
    }

    // 2. Missing cancellation effective date - HTTP 400

    @Test
    void shouldReturn400WhenCancellationEffectiveDateIsMissing()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "reason": "Customer requested cancellation"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/cancellation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 3. Blank cancellation reason - HTTP 400

    @Test
    void shouldReturn400WhenCancellationReasonIsBlank()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "effectiveDate": "2027-06-30",
                    "reason": "   "
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/cancellation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 4. Reinstatement successfully processed - HTTP 201

    @Test
    void shouldProcessReinstatementSuccessfully() throws Exception {

        UUID policyId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();

        PolicyTransactionResponse response =
                new PolicyTransactionResponse(
                        transactionId,
                        "REI-TEST-001",
                        policyId,
                        "REINSTATEMENT",
                        "COMPLETED",
                        LocalDate.of(2027, 6, 30),
                        LocalDate.of(2026, 12, 22),
                        "Customer requested reinstatement",
                        periodId,
                        periodId,
                        LocalDateTime.of(2026, 12, 22, 10, 0)
                );

        when(policyTransactionService.processReinstatement(
                eq(policyId),
                any(ReinstatementRequest.class)
        )).thenReturn(response);

        String requestJson = """
                {
                    "effectiveDate": "2027-06-30",
                    "reason": "Customer requested reinstatement"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/reinstatement")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .value(transactionId.toString()))
                .andExpect(jsonPath("$.transactionNumber")
                        .value("REI-TEST-001"))
                .andExpect(jsonPath("$.transactionType")
                        .value("REINSTATEMENT"))
                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.effectiveDate")
                        .value("2027-06-30"))
                .andExpect(jsonPath("$.reason")
                        .value("Customer requested reinstatement"))
                .andExpect(jsonPath("$.sourcePeriodId")
                        .value(periodId.toString()))
                .andExpect(jsonPath("$.resultingPeriodId")
                        .value(periodId.toString()));

        verify(policyTransactionService).processReinstatement(
                eq(policyId),
                any(ReinstatementRequest.class)
        );
    }

    // 5. Missing reinstatement effective date - HTTP 400

    @Test
    void shouldReturn400WhenReinstatementEffectiveDateIsMissing()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "reason": "Customer requested reinstatement"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/reinstatement")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 6. Blank reinstatement reason - HTTP 400

    @Test
    void shouldReturn400WhenReinstatementReasonIsBlank()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "effectiveDate": "2027-06-30",
                    "reason": "   "
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/reinstatement")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 7. OOS successfully processed - HTTP 201

    @Test
    void shouldProcessOosSuccessfully() throws Exception {

        UUID policyId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();

        PolicyTransactionResponse response =
                new PolicyTransactionResponse(
                        transactionId,
                        "OOS-TEST-001",
                        policyId,
                        "OOS",
                        "COMPLETED",
                        LocalDate.of(2027, 4, 30),
                        LocalDate.of(2026, 12, 22),
                        "Correct previous policy premium",
                        periodId,
                        periodId,
                        LocalDateTime.of(2026, 12, 22, 10, 0)
                );

        when(policyTransactionService.processOos(
                eq(policyId),
                any(OosRequest.class)
        )).thenReturn(response);

        String requestJson = """
                {
                    "effectiveDate": "2027-04-30",
                    "revisedPremium": 15000.00,
                    "reason": "Correct previous policy premium"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/oos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .value(transactionId.toString()))
                .andExpect(jsonPath("$.transactionNumber")
                        .value("OOS-TEST-001"))
                .andExpect(jsonPath("$.transactionType")
                        .value("OOS"))
                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.effectiveDate")
                        .value("2027-04-30"))
                .andExpect(jsonPath("$.reason")
                        .value("Correct previous policy premium"))
                .andExpect(jsonPath("$.sourcePeriodId")
                        .value(periodId.toString()))
                .andExpect(jsonPath("$.resultingPeriodId")
                        .value(periodId.toString()));

        verify(policyTransactionService).processOos(
                eq(policyId),
                any(OosRequest.class)
        );
    }

    // 8. Missing OOS effective date - HTTP 400

    @Test
    void shouldReturn400WhenOosEffectiveDateIsMissing()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "revisedPremium": 15000.00,
                    "reason": "Correct previous policy premium"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/oos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 9. OOS requires at least one revised value - HTTP 400

    @Test
    void shouldReturn400WhenOosHasNoRevisedValues()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "effectiveDate": "2027-04-30",
                    "reason": "Correct previous policy details"
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/oos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }

    // 10. Blank OOS reason - HTTP 400

    @Test
    void shouldReturn400WhenOosReasonIsBlank()
            throws Exception {

        UUID policyId = UUID.randomUUID();

        String requestJson = """
                {
                    "effectiveDate": "2027-04-30",
                    "revisedPremium": 15000.00,
                    "reason": "   "
                }
                """;

        mockMvc.perform(post(
                        BASE_URL + "/" + policyId + "/transactions/oos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyTransactionService);
    }
}