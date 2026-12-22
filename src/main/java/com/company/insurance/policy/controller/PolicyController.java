package com.company.insurance.policy.controller;

import com.company.insurance.policy.dto.CancellationRequest;
import com.company.insurance.policy.dto.MtaRequest;
import com.company.insurance.policy.dto.OosRequest;
import com.company.insurance.policy.dto.PolicyResponse;
import com.company.insurance.policy.dto.PolicyTransactionResponse;
import com.company.insurance.policy.dto.ReinstatementRequest;
import com.company.insurance.policy.dto.RenewalRequest;
import com.company.insurance.policy.service.PolicyService;
import com.company.insurance.policy.service.PolicyTransactionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/policies")
@Tag(
        name = "Policy Management",
        description = "APIs for retrieving policies and processing policy transactions"
)
public class PolicyController {

    private final PolicyService policyService;
    private final PolicyTransactionService policyTransactionService;

    public PolicyController(
            PolicyService policyService,
            PolicyTransactionService policyTransactionService
    ) {
        this.policyService = policyService;
        this.policyTransactionService = policyTransactionService;
    }

    // 1. Get policies by customer ID
    @GetMapping("/customer/{customerId}")
    @Operation(
            summary = "Get policies by customer",
            description = "Retrieves all policies associated with a customer."
    )
    public ResponseEntity<List<PolicyResponse>> getPoliciesByCustomer(
            @PathVariable UUID customerId
    ) {
        return ResponseEntity.ok(
                policyService.getPoliciesByCustomer(customerId)
        );
    }

    // 2. Process MTA transaction
    @PostMapping("/{policyId}/transactions")
    @Operation(
            summary = "Process a policy MTA",
            description = "Processes a mid-term adjustment to an active policy."
    )
    public ResponseEntity<PolicyTransactionResponse> processMta(
            @PathVariable UUID policyId,
            @Valid @RequestBody MtaRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processMta(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 3. Process Renewal transaction
    @PostMapping("/{policyId}/transactions/renewal")
    @Operation(
            summary = "Process a policy renewal",
            description = "Expires the current policy period and creates "
                    + "the next active policy period."
    )
    public ResponseEntity<PolicyTransactionResponse> processRenewal(
            @PathVariable UUID policyId,
            @Valid @RequestBody RenewalRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processRenewal(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 4. Process Cancellation transaction
    @PostMapping("/{policyId}/transactions/cancellation")
    @Operation(
            summary = "Process a policy cancellation",
            description = "Cancels the active policy period and records "
                    + "before-and-after policy snapshots."
    )
    public ResponseEntity<PolicyTransactionResponse> processCancellation(
            @PathVariable UUID policyId,
            @Valid @RequestBody CancellationRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processCancellation(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 5. Process Reinstatement transaction
    @PostMapping("/{policyId}/transactions/reinstatement")
    @Operation(
            summary = "Process a policy reinstatement",
            description = "Reinstates a cancelled policy period and records "
                    + "before-and-after policy snapshots."
    )
    public ResponseEntity<PolicyTransactionResponse> processReinstatement(
            @PathVariable UUID policyId,
            @Valid @RequestBody ReinstatementRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processReinstatement(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 6. Process Out of Sequence transaction
    @PostMapping("/{policyId}/transactions/oos")
    @Operation(
            summary = "Process an out-of-sequence policy transaction",
            description = "Processes a policy adjustment with an effective date "
                    + "earlier than an existing transaction. The request is "
                    + "rejected when a later completed transaction exists "
                    + "on the same policy period."
    )
    public ResponseEntity<PolicyTransactionResponse> processOos(
            @PathVariable UUID policyId,
            @Valid @RequestBody OosRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processOos(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}