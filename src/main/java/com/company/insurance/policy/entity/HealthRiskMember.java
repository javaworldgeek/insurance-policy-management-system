package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "health_risk_members")
@Getter
@Setter
public class HealthRiskMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "health_risk_detail_id",
            nullable = false
    )
    private HealthRiskDetails healthRiskDetails;

    @Column(name = "member_name", nullable = false, length = 150)
    private String memberName;

    @Column(name = "relationship", nullable = false, length = 20)
    private String relationship;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "pre_existing_conditions", nullable = false)
    private Boolean preExistingConditions;

    @Column(name = "previous_claims_count", nullable = false)
    private Integer previousClaimsCount = 0;
}