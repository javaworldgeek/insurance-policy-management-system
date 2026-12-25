package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RenewalRequest {

    @NotNull(message = "Effective date is required")
    @Schema(
            description = "Date on which the renewed policy period begins",
            example = "2028-01-01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate effectiveDate;

    @NotNull(message = "New policy end date is required")
    @Schema(
            description = "End date of the renewed policy period",
            example = "2028-12-31",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate newEndDate;

    @NotNull(message = "Renewal premium is required")
    @DecimalMin(
            value = "0.01",
            message = "Renewal premium must be greater than zero"
    )
    @Digits(integer = 10, fraction = 2)
    @Schema(
            description = "Annual premium applicable to the renewed policy",
            example = "15000.00",
            minimum = "0.01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private BigDecimal revisedPremium;

    @NotNull(message = "Renewal coverage amount is required")
    @DecimalMin(
            value = "0.01",
            message = "Renewal coverage amount must be greater than zero"
    )
    @Digits(integer = 12, fraction = 2)
    @Schema(
            description = "Coverage amount applicable to the renewed policy",
            example = "1300000.00",
            minimum = "0.01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private BigDecimal revisedCoverageAmount;

    @NotBlank(message = "Renewal reason is required")
    @Schema(
            description = "Business reason for renewing the policy",
            example = "Annual policy renewal",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String reason;

    public RenewalRequest() {
    }

    public RenewalRequest(
            LocalDate effectiveDate,
            LocalDate newEndDate,
            BigDecimal revisedPremium,
            BigDecimal revisedCoverageAmount,
            String reason
    ) {
        this.effectiveDate = effectiveDate;
        this.newEndDate = newEndDate;
        this.revisedPremium = revisedPremium;
        this.revisedCoverageAmount = revisedCoverageAmount;
        this.reason = reason;
    }

    @AssertTrue(message = "Renewal end date must be after effective date")
    @Schema(hidden = true)
    public boolean isValidCoveragePeriod() {
        return effectiveDate == null
                || newEndDate == null
                || newEndDate.isAfter(effectiveDate);
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public LocalDate getNewEndDate() {
        return newEndDate;
    }

    public void setNewEndDate(LocalDate newEndDate) {
        this.newEndDate = newEndDate;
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