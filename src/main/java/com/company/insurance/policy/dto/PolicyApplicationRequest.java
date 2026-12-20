package com.company.insurance.policy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class PolicyApplicationRequest {

    @NotNull(message = "Customer ID is required")
    private UUID customerId;

    @NotNull(message = "Product ID is required")
    private UUID productId;

    @NotNull(message = "Requested start date is required")
    private LocalDate requestedStartDate;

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
    private BigDecimal requestedCoverageAmount;

    public PolicyApplicationRequest() {
    }

    public PolicyApplicationRequest(
            UUID customerId,
            UUID productId,
            LocalDate requestedStartDate,
            BigDecimal requestedCoverageAmount) {

        this.customerId = customerId;
        this.productId = productId;
        this.requestedStartDate = requestedStartDate;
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

    public BigDecimal getRequestedCoverageAmount() {
        return requestedCoverageAmount;
    }

    public void setRequestedCoverageAmount(
            BigDecimal requestedCoverageAmount) {
        this.requestedCoverageAmount = requestedCoverageAmount;
    }
}