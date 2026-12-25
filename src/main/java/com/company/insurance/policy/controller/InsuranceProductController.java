package com.company.insurance.policy.controller;

import com.company.insurance.exception.ApiErrorResponse;
import com.company.insurance.policy.dto.InsuranceProductResponse;
import com.company.insurance.policy.service.InsuranceProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@Tag(
    name = "Insurance Product Management",
    description = "APIs for retrieving and managing insurance products"
)
public class InsuranceProductController {

    private final InsuranceProductService insuranceProductService;

    // Constructor Injection
    public InsuranceProductController(
            InsuranceProductService insuranceProductService) {
        this.insuranceProductService = insuranceProductService;
    }

    // 1. Get all insurance products
    @GetMapping
    @Operation(
        summary = "Get all insurance products",
        description = "Retrieves all insurance products registered in the system.",
        operationId = "getAllInsuranceProducts"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Insurance products retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(
                    schema = @Schema(
                        implementation = InsuranceProductResponse.class
                    )
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = ApiErrorResponse.class
                )
            )
        )
    })
    public ResponseEntity<List<InsuranceProductResponse>> getAllProducts() {

        return ResponseEntity.ok(
                insuranceProductService.getAllProducts()
        );
    }

    // 2. Get insurance product by ID
    @GetMapping("/{id}")
    @Operation(
        summary = "Get insurance product by ID",
        description = "Retrieves insurance product details using its unique identifier.",
        operationId = "getInsuranceProductById"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Insurance product retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = InsuranceProductResponse.class
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Insurance product not found",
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
                schema = @Schema(
                    implementation = ApiErrorResponse.class
                )
            )
        )
    })
    public ResponseEntity<InsuranceProductResponse> getProductById(

            @Parameter(
                description = "Unique insurance product identifier",
                example = "20000000-0000-0000-0000-000000000001"
            )
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                insuranceProductService.getProductById(id)
        );
    }

    // 3. Get all active insurance products
    @GetMapping("/active")
    @Operation(
        summary = "Get all active insurance products",
        description = "Retrieves all insurance products currently marked as active.",
        operationId = "getAllActiveInsuranceProducts"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Active insurance products retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(
                    schema = @Schema(
                        implementation = InsuranceProductResponse.class
                    )
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    implementation = ApiErrorResponse.class
                )
            )
        )
    })
    public ResponseEntity<List<InsuranceProductResponse>> getActiveProducts() {

        return ResponseEntity.ok(
                insuranceProductService.getActiveProducts()
        );
    }
}