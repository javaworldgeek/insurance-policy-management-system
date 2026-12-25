package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Result of a risk assessment performed against a policy application.")
public class RiskAssessmentResponse {

    @Schema(description = "Unique risk assessment identifier.", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID riskAssessmentId;

    @Schema(description = "Identifier of the assessed policy application.", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID applicationId;

    @Schema(description = "Sequential assessment number for the application.", example = "1")
    private Integer assessmentNumber;

    @Schema(description = "Risk assessment decision.", allowableValues = {"ACCEPTED", "REFERRED", "REJECTED"}, example = "ACCEPTED")
    private String outcome;

    @Schema(description = "Calculated risk score, when available. The entity permits this value to be null.", example = "25.50", nullable = true)
    private BigDecimal riskScore;

    @Schema(description = "Explanation or reason associated with the assessment.", example = "Risk is within the acceptable underwriting threshold.", nullable = true)
    private String reason;

    @Schema(description = "User or system that performed the assessment.", example = "SYSTEM")
    private String assessedBy;

    @Schema(description = "Timestamp when the assessment was performed.", example = "2027-01-01T10:30:00")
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

    public UUID getRiskAssessmentId() { return riskAssessmentId; }
    public void setRiskAssessmentId(UUID riskAssessmentId) { this.riskAssessmentId = riskAssessmentId; }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }

    public Integer getAssessmentNumber() { return assessmentNumber; }
    public void setAssessmentNumber(Integer assessmentNumber) { this.assessmentNumber = assessmentNumber; }

    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }

    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getAssessedBy() { return assessedBy; }
    public void setAssessedBy(String assessedBy) { this.assessedBy = assessedBy; }

    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }
}