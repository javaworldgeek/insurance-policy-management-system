package com.company.insurance.policy.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class RiskAssessmentResponse {

    private UUID riskAssessmentId;
    private UUID applicationId;
    private Integer assessmentNumber;
    private String outcome;
    private BigDecimal riskScore;
    private String reason;
    private String assessedBy;
    private LocalDateTime assessedAt;

    public RiskAssessmentResponse() {
    }

    public RiskAssessmentResponse(
            UUID riskAssessmentId,
            UUID applicationId,
            Integer assessmentNumber,
            String outcome,
            BigDecimal riskScore,
            String reason,
            String assessedBy,
            LocalDateTime assessedAt) {

        this.riskAssessmentId = riskAssessmentId;
        this.applicationId = applicationId;
        this.assessmentNumber = assessmentNumber;
        this.outcome = outcome;
        this.riskScore = riskScore;
        this.reason = reason;
        this.assessedBy = assessedBy;
        this.assessedAt = assessedAt;
    }

    public UUID getRiskAssessmentId() {
        return riskAssessmentId;
    }

    public void setRiskAssessmentId(UUID riskAssessmentId) {
        this.riskAssessmentId = riskAssessmentId;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(UUID applicationId) {
        this.applicationId = applicationId;
    }

    public Integer getAssessmentNumber() {
        return assessmentNumber;
    }

    public void setAssessmentNumber(Integer assessmentNumber) {
        this.assessmentNumber = assessmentNumber;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public BigDecimal getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(BigDecimal riskScore) {
        this.riskScore = riskScore;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getAssessedBy() {
        return assessedBy;
    }

    public void setAssessedBy(String assessedBy) {
        this.assessedBy = assessedBy;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(LocalDateTime assessedAt) {
        this.assessedAt = assessedAt;
    }
}