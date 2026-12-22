package com.company.insurance.policy.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class OosRequest {

    @NotNull(message = "Effective date is required")
    private LocalDate effectiveDate;

    @DecimalMin(
            value = "0.01",
            message = "Revised premium must be greater than zero"
    )
    @Digits(
            integer = 10,
            fraction = 2,
            message = "Revised premium must have at most 10 integer digits and 2 decimal places"
    )
    private BigDecimal revisedPremium;

    @DecimalMin(
            value = "0.01",
            message = "Revised coverage amount must be greater than zero"
    )
    @Digits(
            integer = 12,
            fraction = 2,
            message = "Revised coverage amount must have at most 12 integer digits and 2 decimal places"
    )
    private BigDecimal revisedCoverageAmount;

    @NotBlank(message = "Reason is required")
    private String reason;

    public OosRequest() {
    }

    public OosRequest(
            LocalDate effectiveDate,
            BigDecimal revisedPremium,
            BigDecimal revisedCoverageAmount,
            String reason
    ) {
        this.effectiveDate = effectiveDate;
        this.revisedPremium = revisedPremium;
        this.revisedCoverageAmount = revisedCoverageAmount;
        this.reason = reason;
    }

    @AssertTrue(message = "At least one of revised premium or revised coverage amount must be provided")
    public boolean isAtLeastOneChangeProvided() {
        return revisedPremium != null || revisedCoverageAmount != null;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public BigDecimal getRevisedPremium() {
        return revisedPremium;
    }

    public void setRevisedPremium(BigDecimal revisedPremium) {
        this.revisedPremium = revisedPremium;
    }

    public BigDecimal getRevisedCoverageAmount() {
        return revisedCoverageAmount;
    }

    public void setRevisedCoverageAmount(BigDecimal revisedCoverageAmount) {
        this.revisedCoverageAmount = revisedCoverageAmount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}