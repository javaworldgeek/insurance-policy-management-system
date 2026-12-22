package com.company.insurance.policy.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class CancellationRequest {

    @NotNull(message = "Cancellation effective date is required")
    private LocalDate effectiveDate;

    @NotBlank(message = "Cancellation reason is required")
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