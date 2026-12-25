package com.company.insurance.policy.controller;

import com.company.insurance.exception.ApiErrorResponse;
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
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
        description = "APIs for retrieving policies and processing "
                + "Mid-Term Adjustments, renewals, cancellations, "
                + "reinstatements and out-of-sequence transactions."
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

    @GetMapping("/customer/{customerId}")
    @Operation(
            operationId = "getPoliciesByCustomer",
            summary = "Get policies by customer",
            description = "Retrieves all policies associated with the "
                    + "specified customer. Returns an empty list when "
                    + "the customer has no associated policies."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Policies retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = PolicyResponse.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected application error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<List<PolicyResponse>> getPoliciesByCustomer(
            @Parameter(
                    description = "Unique identifier of the customer",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @PathVariable UUID customerId
    ) {
        return ResponseEntity.ok(
                policyService.getPoliciesByCustomer(customerId)
        );
    }

    @PostMapping("/{policyId}/transactions")
    @Operation(
            operationId = "processPolicyMta",
            summary = "Process a policy Mid-Term Adjustment",
            description = "Processes an MTA against the active policy period. "
                    + "At least one of revisedPremium or revisedCoverageAmount "
                    + "must be provided. The effective date must fall within "
                    + "the active policy period. Before-and-after policy "
                    + "snapshots are recorded."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "MTA transaction processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PolicyTransactionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request validation failed or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Policy not found, no active policy period, "
                            + "invalid effective date or unexpected error. "
                            + "These exceptions currently map to HTTP 500.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PolicyTransactionResponse> processMta(
            @Parameter(
                    description = "Unique identifier of the policy",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @PathVariable UUID policyId,
            @Valid @RequestBody MtaRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processMta(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{policyId}/transactions/renewal")
    @Operation(
            operationId = "processPolicyRenewal",
            summary = "Process a policy renewal",
            description = "Expires the current policy period and creates "
                    + "the next active policy period. The renewal effective "
                    + "date must be the day after the current policy period "
                    + "ends. The active period must be the latest term. "
                    + "The new period receives the requested premium and "
                    + "coverage amount."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Renewal transaction processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PolicyTransactionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request validation failed or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Policy not found, no active period, "
                            + "active period is not the latest term, "
                            + "invalid renewal dates or unexpected error. "
                            + "These exceptions currently map to HTTP 500.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PolicyTransactionResponse> processRenewal(
            @Parameter(
                    description = "Unique identifier of the policy",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @PathVariable UUID policyId,
            @Valid @RequestBody RenewalRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processRenewal(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{policyId}/transactions/cancellation")
    @Operation(
            operationId = "processPolicyCancellation",
            summary = "Process a policy cancellation",
            description = "Cancels the active policy period when the "
                    + "requested effective date falls within that period. "
                    + "Records before-and-after policy snapshots and "
                    + "completes the cancellation transaction."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Cancellation transaction processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PolicyTransactionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request validation failed or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Policy not found, no active period, "
                            + "effective date outside the active period "
                            + "or unexpected error. These exceptions "
                            + "currently map to HTTP 500.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PolicyTransactionResponse> processCancellation(
            @Parameter(
                    description = "Unique identifier of the policy",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @PathVariable UUID policyId,
            @Valid @RequestBody CancellationRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processCancellation(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{policyId}/transactions/reinstatement")
    @Operation(
            operationId = "processPolicyReinstatement",
            summary = "Process a policy reinstatement",
            description = "Reactivates a cancelled policy period. "
                    + "Reinstatement is allowed only when a cancelled "
                    + "period exists, no active period already exists, "
                    + "and the effective date falls within the original "
                    + "policy period. Before-and-after snapshots are recorded."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Reinstatement transaction processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PolicyTransactionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request validation failed or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Policy not found, no cancelled period, "
                            + "an active period already exists, invalid "
                            + "effective date or unexpected error. "
                            + "These exceptions currently map to HTTP 500.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PolicyTransactionResponse> processReinstatement(
            @Parameter(
                    description = "Unique identifier of the policy",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @PathVariable UUID policyId,
            @Valid @RequestBody ReinstatementRequest request
    ) {
        PolicyTransactionResponse response =
                policyTransactionService.processReinstatement(policyId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{policyId}/transactions/oos")
    @Operation(
            operationId = "processPolicyOutOfSequence",
            summary = "Process an out-of-sequence policy transaction",
            description = "Processes a policy adjustment with an effective "
                    + "date within the active policy period. The request is "
                    + "rejected when a later-dated completed transaction "
                    + "exists on the same source policy period. The current "
                    + "implementation does not replay or reconstruct the "
                    + "subsequent transaction chain."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Out-of-sequence transaction processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PolicyTransactionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request validation failed or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Policy not found, no active period, "
                            + "invalid effective date, conflicting later "
                            + "completed transaction or unexpected error. "
                            + "These exceptions currently map to HTTP 500.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PolicyTransactionResponse> processOos(
            @Parameter(
                    description = "Unique identifier of the policy",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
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