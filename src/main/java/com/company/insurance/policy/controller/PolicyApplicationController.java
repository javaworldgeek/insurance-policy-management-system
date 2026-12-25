package com.company.insurance.policy.controller;

import com.company.insurance.exception.ApiErrorResponse;
import com.company.insurance.policy.dto.PolicyApplicationRequest;
import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.service.PolicyApplicationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@Tag(
    name = "Policy Application Management",
    description = "APIs for retrieving and managing policy applications"
)
public class PolicyApplicationController {

    private final PolicyApplicationService policyApplicationService;

    // Constructor Injection
    public PolicyApplicationController(
            PolicyApplicationService policyApplicationService) {
        this.policyApplicationService = policyApplicationService;
    }

    // 0. Create a new policy application
    @PostMapping
    @Operation(
        summary = "Create a new policy application",
        description = "Creates a New Business application after validating the customer and insurance product.",
        operationId = "createPolicyApplication"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Policy application created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = PolicyApplicationResponse.class
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid application request",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Customer or insurance product not found",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "422",
            description = "Insurance product is inactive or product eligibility validation failed",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        )
    })
    public ResponseEntity<PolicyApplicationResponse> createApplication(
            @Valid @RequestBody PolicyApplicationRequest request) {

        PolicyApplicationResponse response =
                policyApplicationService.createApplication(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 1. Get all applications
    @GetMapping
    @Operation(
        summary = "Get all policy applications",
        description = "Retrieves all policy applications registered in the system.",
        operationId = "getAllPolicyApplications"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Applications retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(
                    schema = @Schema(
                        implementation = PolicyApplicationResponse.class
                    )
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        )
    })
    public ResponseEntity<List<PolicyApplicationResponse>>
            getAllApplications() {

        return ResponseEntity.ok(
                policyApplicationService.getAllApplications()
        );
    }

    // 2. Get application by ID
    @GetMapping("/{id}")
    @Operation(
        summary = "Get policy application by ID",
        description = "Retrieves a policy application using its unique identifier.",
        operationId = "getPolicyApplicationById"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Application retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = PolicyApplicationResponse.class
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Policy application not found",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = ApiErrorResponse.class
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        )
    })
    public ResponseEntity<PolicyApplicationResponse>
            getApplicationById(

            @Parameter(
                description = "Unique policy application identifier",
                example = "30000000-0000-0000-0000-000000000001"
            )
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationById(id)
        );
    }

    // 3. Get applications by customer ID
    @GetMapping("/customer/{customerId}")
    @Operation(
        summary = "Get applications by customer",
        description = "Retrieves all policy applications associated with a customer.",
        operationId = "getPolicyApplicationsByCustomer"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Customer applications retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(
                    schema = @Schema(
                        implementation = PolicyApplicationResponse.class
                    )
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        )
    })
    public ResponseEntity<List<PolicyApplicationResponse>>
            getApplicationsByCustomer(

            @Parameter(
                description = "Unique customer identifier",
                example = "10000000-0000-0000-0000-000000000001"
            )
            @PathVariable UUID customerId) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationsByCustomer(customerId)
        );
    }

    // 4. Get applications by status
    @GetMapping("/status/{status}")
    @Operation(
        summary = "Get applications by status",
        description = "Retrieves policy applications matching the specified status.",
        operationId = "getPolicyApplicationsByStatus"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Applications retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(
                    schema = @Schema(
                        implementation = PolicyApplicationResponse.class
                    )
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApiErrorResponse.class)
            )
        )
    })
    public ResponseEntity<List<PolicyApplicationResponse>>
            getApplicationsByStatus(

            @Parameter(
                description = "Policy application status",
                example = "ISSUED"
            )
            @PathVariable String status) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationsByStatus(status)
        );
    }
}