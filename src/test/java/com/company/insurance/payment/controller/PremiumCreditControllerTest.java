package com.company.insurance.payment.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.payment.dto.PremiumCreditAllocationDetailResponse;
import com.company.insurance.payment.dto.PremiumCreditAllocationResponse;
import com.company.insurance.payment.dto.PremiumCreditAllocationReversalResponse;
import com.company.insurance.payment.service.PremiumCreditAllocationReversalService;
import com.company.insurance.payment.service.PremiumCreditAllocationService;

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
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PremiumCreditControllerTest {

    @Mock
    private PremiumCreditAllocationService premiumCreditAllocationService;

    @Mock
    private PremiumCreditAllocationReversalService
            premiumCreditAllocationReversalService;

    @InjectMocks
    private PremiumCreditController premiumCreditController;

    private MockMvc mockMvc;

    private UUID creditObligationId;
    private UUID chargeObligationId;
    private UUID allocationId;
    private UUID reversalAllocationId;

    @BeforeEach
    void setUp() {

        creditObligationId = UUID.randomUUID();
        chargeObligationId = UUID.randomUUID();
        allocationId = UUID.randomUUID();
        reversalAllocationId = UUID.randomUUID();

        mockMvc = MockMvcBuilders
                .standaloneSetup(premiumCreditController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // =========================================================
    // SUCCESSFUL CREDIT ALLOCATION
    // =========================================================

    @Test
    void shouldReturnOkWhenCreditIsAllocatedSuccessfully()
            throws Exception {

        PremiumCreditAllocationDetailResponse detail =
                new PremiumCreditAllocationDetailResponse(
                        chargeObligationId,
                        "OBL-2026-000001",
                        new BigDecimal("4000.00"));

        PremiumCreditAllocationResponse response =
                new PremiumCreditAllocationResponse(
                        creditObligationId,
                        "CRD-2026-000001",
                        new BigDecimal("4000.00"),
                        BigDecimal.ZERO,
                        List.of(detail));

        when(premiumCreditAllocationService.allocateCredit(
                creditObligationId))
                .thenReturn(response);

        mockMvc.perform(post(
                        "/api/v1/premium-credits/{creditObligationId}/allocate",
                        creditObligationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditObligationId")
                        .value(creditObligationId.toString()))
                .andExpect(jsonPath("$.creditObligationNumber")
                        .value("CRD-2026-000001"))
                .andExpect(jsonPath("$.totalAllocatedAmount")
                        .value(4000.00))
                .andExpect(jsonPath("$.remainingCreditAmount")
                        .value(0.00))
                .andExpect(jsonPath("$.allocations[0].chargeObligationId")
                        .value(chargeObligationId.toString()))
                .andExpect(jsonPath("$.allocations[0].chargeObligationNumber")
                        .value("OBL-2026-000001"))
                .andExpect(jsonPath("$.allocations[0].allocatedAmount")
                        .value(4000.00));

        verify(premiumCreditAllocationService)
                .allocateCredit(creditObligationId);
    }

    // =========================================================
    // SUCCESSFUL CREDIT ALLOCATION REVERSAL
    // =========================================================

    @Test
    void shouldReturnOkWhenCreditAllocationIsReversed()
            throws Exception {

        PremiumCreditAllocationReversalResponse response =
                new PremiumCreditAllocationReversalResponse(
                        allocationId,
                        reversalAllocationId,
                        creditObligationId,
                        chargeObligationId,
                        new BigDecimal("10000.00"),
                        new BigDecimal("2500.00"),
                        new BigDecimal("7500.00"),
                        new BigDecimal("2500.00"),
                        new BigDecimal("2500.00"));

        when(premiumCreditAllocationReversalService.reverseAllocation(
                allocationId,
                new BigDecimal("2500.00")))
                .thenReturn(response);

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reversalAmount": 2500.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalAllocationId")
                        .value(allocationId.toString()))
                .andExpect(jsonPath("$.reversalAllocationId")
                        .value(reversalAllocationId.toString()))
                .andExpect(jsonPath("$.creditObligationId")
                        .value(creditObligationId.toString()))
                .andExpect(jsonPath("$.chargeObligationId")
                        .value(chargeObligationId.toString()))
                .andExpect(jsonPath("$.originalAllocatedAmount")
                        .value(10000.00))
                .andExpect(jsonPath("$.reversedAmount")
                        .value(2500.00))
                .andExpect(jsonPath("$.remainingReversibleAmount")
                        .value(7500.00))
                .andExpect(jsonPath("$.updatedAvailableCreditAmount")
                        .value(2500.00))
                .andExpect(jsonPath("$.updatedOutstandingChargeAmount")
                        .value(2500.00));

        verify(premiumCreditAllocationReversalService)
                .reverseAllocation(
                        allocationId,
                        new BigDecimal("2500.00"));
    }

    // =========================================================
    // REVERSAL ERROR HANDLING
    // =========================================================

    @Test
    void shouldReturnNotFoundWhenAllocationDoesNotExist()
            throws Exception {

        when(premiumCreditAllocationReversalService.reverseAllocation(
                allocationId,
                new BigDecimal("1000.00")))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Premium credit allocation not found"));

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reversalAmount": 1000.00
                                }
                                """))
                .andExpect(status().isNotFound());

        verify(premiumCreditAllocationReversalService)
                .reverseAllocation(
                        allocationId,
                        new BigDecimal("1000.00"));
    }

    @Test
    void shouldReturnConflictWhenReversalExceedsRemainingAmount()
            throws Exception {

        when(premiumCreditAllocationReversalService.reverseAllocation(
                allocationId,
                new BigDecimal("5000.00")))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Reversal amount exceeds remaining reversible amount"));

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reversalAmount": 5000.00
                                }
                                """))
                .andExpect(status().isConflict());

        verify(premiumCreditAllocationReversalService)
                .reverseAllocation(
                        allocationId,
                        new BigDecimal("5000.00"));
    }

    @Test
    void shouldReturnBadRequestWhenReversalAmountIsZero()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reversalAmount": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(premiumCreditAllocationReversalService);
    }

    @Test
    void shouldReturnBadRequestWhenReversalAmountIsMissing()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        allocationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(premiumCreditAllocationReversalService);
    }

    @Test
    void shouldReturnBadRequestWhenAllocationIdIsInvalid()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/premium-credits/allocations/{allocationId}/reversal",
                        "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reversalAmount": 1000.00
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(premiumCreditAllocationReversalService);
    }

    // =========================================================
    // EXISTING CREDIT ALLOCATION ERROR HANDLING
    // =========================================================

    @Test
    void shouldReturnNotFoundWhenCreditDoesNotExist()
            throws Exception {

        when(premiumCreditAllocationService.allocateCredit(
                creditObligationId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Premium credit obligation not found"));

        mockMvc.perform(post(
                        "/api/v1/premium-credits/{creditObligationId}/allocate",
                        creditObligationId))
                .andExpect(status().isNotFound());

        verify(premiumCreditAllocationService)
                .allocateCredit(creditObligationId);
    }

    @Test
    void shouldReturnBadRequestWhenObligationIsNotCredit()
            throws Exception {

        when(premiumCreditAllocationService.allocateCredit(
                creditObligationId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only CREDIT obligations can be allocated"));

        mockMvc.perform(post(
                        "/api/v1/premium-credits/{creditObligationId}/allocate",
                        creditObligationId))
                .andExpect(status().isBadRequest());

        verify(premiumCreditAllocationService)
                .allocateCredit(creditObligationId);
    }

    @Test
    void shouldReturnConflictWhenCreditIsCancelled()
            throws Exception {

        when(premiumCreditAllocationService.allocateCredit(
                creditObligationId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cancelled credit obligations cannot be allocated"));

        mockMvc.perform(post(
                        "/api/v1/premium-credits/{creditObligationId}/allocate",
                        creditObligationId))
                .andExpect(status().isConflict());

        verify(premiumCreditAllocationService)
                .allocateCredit(creditObligationId);
    }

    @Test
    void shouldReturnBadRequestWhenCreditObligationIdIsInvalid()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/premium-credits/{creditObligationId}/allocate",
                        "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(premiumCreditAllocationService);
    }
}