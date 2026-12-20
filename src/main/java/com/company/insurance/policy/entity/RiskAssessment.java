package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "risk_assessments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_application_assessment_number",
                        columnNames = {
                                "application_id",
                                "assessment_number"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_risk_assessments_application",
                        columnList = "application_id, assessment_number"
                ),
                @Index(
                        name = "idx_risk_assessments_outcome",
                        columnList = "outcome"
                )
        }
)
@Getter
@Setter
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Associated policy application

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private PolicyApplication application;

    // Assessment sequence for the application

    @Column(name = "assessment_number", nullable = false)
    private Integer assessmentNumber;

    // ACCEPTED, REFERRED or REJECTED

    @Column(name = "outcome", nullable = false, length = 20)
    private String outcome;

    // Risk score between 0 and 100

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Column(name = "reason", length = 1000)
    private String reason;

    // Assessment information

    @Column(name = "assessed_by", nullable = false, length = 100)
    private String assessedBy;

    @Column(name = "assessed_at", nullable = false)
    private LocalDateTime assessedAt;

    // Audit fields

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();

        if (assessedAt == null) {
            assessedAt = now;
        }

        if (assessedBy == null) {
            assessedBy = "SYSTEM";
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}