package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "health_risk_details")
@Getter
@Setter
public class HealthRiskDetails {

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

    // Family-level health information

    @Column(name = "number_of_members", nullable = false)
    private Integer numberOfMembers;

    @Column(name = "family_medical_declaration", nullable = false)
    private Boolean familyMedicalDeclaration;

    @Column(name = "previous_family_claims_count", nullable = false)
    private Integer previousFamilyClaimsCount = 0;

    // Individual insured members

    @OneToMany(
            mappedBy = "healthRiskDetails",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<HealthRiskMember> members = new ArrayList<>();

    // Maintain both sides of the relationship

    public void addMember(HealthRiskMember member) {
        members.add(member);
        member.setHealthRiskDetails(this);
    }

    public void removeMember(HealthRiskMember member) {
        members.remove(member);
        member.setHealthRiskDetails(null);
    }
}