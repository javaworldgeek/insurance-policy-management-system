package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.HealthRiskDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HealthRiskDetailsRepository
        extends JpaRepository<HealthRiskDetails, UUID> {

    Optional<HealthRiskDetails> findByRiskAssessment_Id(UUID riskAssessmentId);
}