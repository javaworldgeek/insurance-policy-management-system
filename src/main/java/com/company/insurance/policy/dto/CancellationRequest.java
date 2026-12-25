package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(
        name = "CancellationRequest",
        description = "Request details required to cancel an active insurance policy."
)
public class CancellationRequest {

    @NotNull(message = "Cancellation effective date is required")
    @Schema(
            description = "Date from which the policy cancellation takes effect. Must fall within the active policy period.",
            example = "2028-03-01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate effectiveDate;

    @NotBlank(message = "Cancellation reason is required")
    @Schema(
            description = "Business reason for cancelling the policy.",
            example = "Customer requested policy cancellation",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String reason;

    public CancellationRequest() {
    }

    public CancellationRequest(LocalDate effectiveDate, String reason) {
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