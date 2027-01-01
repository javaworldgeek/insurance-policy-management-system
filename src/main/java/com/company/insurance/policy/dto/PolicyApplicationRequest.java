package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
    description = "Request payload for submitting a new insurance policy application."
)
public class PolicyApplicationRequest {

    @NotNull(message = "Customer ID is required")
    @Schema(
        description = "Unique identifier of the customer submitting the insurance application.",
        example = "550e8400-e29b-41d4-a716-446655440000",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private UUID customerId;

    @NotNull(message = "Product ID is required")
    @Schema(
        description = "Unique identifier of the insurance product selected for the application.",
        example = "660e8400-e29b-41d4-a716-446655440001",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private UUID productId;

    @NotNull(message = "Requested start date is required")
    @Schema(
        description = "Requested effective start date of the insurance policy.",
        example = "2027-01-01",
        type = "string",
        format = "date",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate requestedStartDate;

    @NotNull(message = "Requested end date is required")
    @Schema(
        description = "Requested effective end date of the insurance policy.",
        example = "2027-12-31",
        type = "string",
        format = "date",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate requestedEndDate;

    @NotNull(message = "Requested coverage amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Requested coverage amount must be greater than zero"
    )
    @Digits(
        integer = 12,
        fraction = 2,
        message = "Coverage amount must have at most 12 integer digits and 2 decimal places"
    )
    @Schema(
        description = "Total insurance coverage amount requested by the customer. Must be greater than zero, with up to 12 integer digits and 2 decimal places.",
        example = "5000000.00",
        minimum = "0.01",
        maximum = "999999999999.99",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private BigDecimal requestedCoverageAmount;

    public PolicyApplicationRequest() {
    }

    public PolicyApplicationRequest(
            UUID customerId,
            UUID productId,
            LocalDate requestedStartDate,
            LocalDate requestedEndDate,
            BigDecimal requestedCoverageAmount) {

        this.customerId = customerId;
        this.productId = productId;
        this.requestedStartDate = requestedStartDate;
        this.requestedEndDate = requestedEndDate;
        this.requestedCoverageAmount = requestedCoverageAmount;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public LocalDate getRequestedStartDate() {
        return requestedStartDate;
    }

    public void setRequestedStartDate(LocalDate requestedStartDate) {
        this.requestedStartDate = requestedStartDate;
    }

    public LocalDate getRequestedEndDate() {
        return requestedEndDate;
    }

    public void setRequestedEndDate(LocalDate requestedEndDate) {
        this.requestedEndDate = requestedEndDate;
    }

    public BigDecimal getRequestedCoverageAmount() {
        return requestedCoverageAmount;
    }

    public void setRequestedCoverageAmount(
            BigDecimal requestedCoverageAmount) {
        this.requestedCoverageAmount = requestedCoverageAmount;
    }
}