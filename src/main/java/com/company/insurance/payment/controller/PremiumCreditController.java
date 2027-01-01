package com.company.insurance.payment.controller;

import com.company.insurance.payment.dto.PremiumCreditAllocationResponse;
import com.company.insurance.payment.dto.PremiumCreditAllocationReversalRequest;
import com.company.insurance.payment.dto.PremiumCreditAllocationReversalResponse;
import com.company.insurance.payment.service.PremiumCreditAllocationReversalService;
import com.company.insurance.payment.service.PremiumCreditAllocationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/premium-credits")
@Tag(
        name = "Premium Credits",
        description = "Premium credit allocation management APIs"
)
public class PremiumCreditController {

    private final PremiumCreditAllocationService premiumCreditAllocationService;
    private final PremiumCreditAllocationReversalService
            premiumCreditAllocationReversalService;

    public PremiumCreditController(
            PremiumCreditAllocationService premiumCreditAllocationService,
            PremiumCreditAllocationReversalService
                    premiumCreditAllocationReversalService) {

        this.premiumCreditAllocationService =
                premiumCreditAllocationService;

        this.premiumCreditAllocationReversalService =
                premiumCreditAllocationReversalService;
    }

    @PostMapping("/{creditObligationId}/allocate")
    @Operation(
            summary = "Allocate premium credit against outstanding charges"
    )
    public ResponseEntity<PremiumCreditAllocationResponse> allocateCredit(
            @PathVariable UUID creditObligationId) {

        PremiumCreditAllocationResponse response =
                premiumCreditAllocationService.allocateCredit(
                        creditObligationId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/allocations/{allocationId}/reversal")
    @Operation(
            summary = "Reverse a premium credit allocation",
            description = "Creates an append-only reversal entry for "
                    + "an existing premium credit allocation"
    )
    public ResponseEntity<PremiumCreditAllocationReversalResponse>
            reverseAllocation(
                    @PathVariable UUID allocationId,
                    @Valid @RequestBody
                    PremiumCreditAllocationReversalRequest request) {

        PremiumCreditAllocationReversalResponse response =
                premiumCreditAllocationReversalService.reverseAllocation(
                        allocationId,
                        request.reversalAmount());

        return ResponseEntity.ok(response);
    }
}