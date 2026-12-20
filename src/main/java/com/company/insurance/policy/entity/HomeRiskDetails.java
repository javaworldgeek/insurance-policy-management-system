package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "home_risk_details")
@Getter
@Setter
public class HomeRiskDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "risk_assessment_id",
            nullable = false,
            unique = true
    )
    private RiskAssessment riskAssessment;

    @Column(name = "property_type", nullable = false, length = 30)
    private String propertyType;

    @Column(name = "property_usage", nullable = false, length = 30)
    private String propertyUsage;

    @Column(name = "construction_year", nullable = false)
    private Integer constructionYear;

    @Column(name = "property_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal propertyValue;

    @Column(name = "property_location", nullable = false, length = 255)
    private String propertyLocation;

    @Column(name = "previous_claims_count", nullable = false)
    private Integer previousClaimsCount = 0;
}