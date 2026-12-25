package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(
        name = "MtaRequest",
        description = """
                Request to process a mid-term policy adjustment.
                At least one of revised premium or revised coverage amount
                must be provided. Both fields may be provided together.
                """
)
public class MtaRequest {

    @NotNull(message = "Effective date is required")
    @Schema(
            description = "Date on which the policy adjustment takes effect",
            example = "2027-04-01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate effectiveDate;

    @DecimalMin(
            value = "0.01",
            message = "Revised premium must be greater than zero"
    )
    @Digits(
            integer = 10,
            fraction = 2,
            message = "Premium must have at most 10 integer digits and 2 decimal places"
    )
    @Schema(
            description = "New annual policy premium. Optional when only coverage is being changed. At least one of revisedPremium or revisedCoverageAmount must be provided.",
            example = "14500.00",
            minimum = "0.01"
    )
    private BigDecimal revisedPremium;

    @DecimalMin(
            value = "0.01",
            message = "Revised coverage amount must be greater than zero"
    )
    @Digits(
            integer = 12,
            fraction = 2,
            message = "Coverage amount must have at most 12 integer digits and 2 decimal places"
    )
    @Schema(
            description = "New policy coverage amount. Optional when only premium is being changed. Both revisedPremium and revisedCoverageAmount may be provided together.",
            example = "1200000.00",
            minimum = "0.01"
    )
    private BigDecimal revisedCoverageAmount;

    @NotBlank(message = "Transaction reason is required")
    @Schema(
            description = "Business reason for the mid-term adjustment",
            example = "Customer requested increased coverage",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String reason;

    public MtaRequest() {
    }

    public MtaRequest(
            LocalDate effectiveDate,
            BigDecimal revisedPremium,
            BigDecimal revisedCoverageAmount,
            String reason) {

        this.effectiveDate = effectiveDate;
        this.revisedPremium = revisedPremium;
        this.revisedCoverageAmount = revisedCoverageAmount;
        this.reason = reason;
    }

    @AssertTrue(message = "At least one policy attribute must be changed")
    @Schema(hidden = true)
    public boolean isAtLeastOneChangeSpecified() {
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