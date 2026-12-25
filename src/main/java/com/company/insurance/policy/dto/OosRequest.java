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
        name = "OosRequest",
        description = """
                Request to process an out-of-sequence policy transaction.
                At least one of revised premium or revised coverage amount
                must be provided. Both fields may be provided together.
                """
)
public class OosRequest {

    @NotNull(message = "Effective date is required")
    @Schema(
            description = "Effective date of the out-of-sequence transaction. Must fall within the active policy period.",
            example = "2027-03-01",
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
            message = "Revised premium must have at most 10 integer digits and 2 decimal places"
    )
    @Schema(
            description = "Optional revised policy premium. Must be greater than zero and support up to 10 integer digits and 2 decimal places. At least one of revisedPremium or revisedCoverageAmount must be provided.",
            example = "13000.00",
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
            message = "Revised coverage amount must have at most 12 integer digits and 2 decimal places"
    )
    @Schema(
            description = "Optional revised coverage amount. Must be greater than zero and support up to 12 integer digits and 2 decimal places. Both revisedPremium and revisedCoverageAmount may be provided together.",
            example = "1200000.00",
            minimum = "0.01"
    )
    private BigDecimal revisedCoverageAmount;

    @NotBlank(message = "Reason is required")
    @Schema(
            description = "Business reason for processing the out-of-sequence transaction.",
            example = "Correcting coverage based on a previously effective endorsement",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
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
    @Schema(hidden = true)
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