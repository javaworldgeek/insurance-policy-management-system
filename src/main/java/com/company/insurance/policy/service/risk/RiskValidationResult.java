package com.company.insurance.policy.service.risk;

import java.math.BigDecimal;

public class RiskValidationResult {

    private final String outcome;
    private final BigDecimal riskScore;
    private final String reason;

    public RiskValidationResult(
            String outcome,
            BigDecimal riskScore,
            String reason) {

        this.outcome = outcome;
        this.riskScore = riskScore;
        this.reason = reason;
    }

    public String getOutcome() {
        return outcome;
    }

    public BigDecimal getRiskScore() {
        return riskScore;
    }

    public String getReason() {
        return reason;
    }
}