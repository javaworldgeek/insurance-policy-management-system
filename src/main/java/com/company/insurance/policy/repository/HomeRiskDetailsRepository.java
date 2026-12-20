package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.HomeRiskDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HomeRiskDetailsRepository
        extends JpaRepository<HomeRiskDetails, UUID> {

    Optional<HomeRiskDetails> findByRiskAssessment_Id(UUID riskAssessmentId);
}