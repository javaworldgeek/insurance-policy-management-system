package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "motor_risk_details")
@Getter
@Setter
public class MotorRiskDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Associated risk assessment

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "risk_assessment_id",
            nullable = false,
            unique = true
    )
    private RiskAssessment riskAssessment;

    // Vehicle information

    @Column(
            name = "vehicle_registration_number",
            nullable = false,
            length = 20
    )
    private String vehicleRegistrationNumber;

    @Column(name = "vehicle_make", nullable = false, length = 100)
    private String vehicleMake;

    @Column(name = "vehicle_model", nullable = false, length = 100)
    private String vehicleModel;

    @Column(name = "manufacturing_year", nullable = false)
    private Integer manufacturingYear;

    @Column(name = "vehicle_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal vehicleValue;

    // Vehicle usage: PRIVATE or COMMERCIAL

    @Column(name = "vehicle_usage", nullable = false, length = 30)
    private String vehicleUsage;

    // Previous insurance claims

    @Column(name = "previous_claims_count", nullable = false)
    private Integer previousClaimsCount = 0;
}