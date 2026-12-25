package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(
        name = "ReinstatementRequest",
        description = "Request details required to reinstate a previously cancelled insurance policy."
)
public class ReinstatementRequest {

    @NotNull(message = "Effective date is required")
    @Schema(
            description = "Date from which the cancelled policy becomes active again. Must fall within the original policy period.",
            example = "2028-04-01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate effectiveDate;

    @NotBlank(message = "Reason is required")
    @Schema(
            description = "Business reason for reinstating the cancelled policy.",
            example = "Customer requested reinstatement after resolving outstanding payment",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String reason;

    public ReinstatementRequest() {
    }

    public ReinstatementRequest(LocalDate effectiveDate, String reason) {
        this.effectiveDate = effectiveDate;
        this.reason = reason;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}