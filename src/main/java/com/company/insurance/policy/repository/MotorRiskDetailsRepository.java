package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.MotorRiskDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MotorRiskDetailsRepository
        extends JpaRepository<MotorRiskDetails, UUID> {

    Optional<MotorRiskDetails> findByRiskAssessment_Id(UUID riskAssessmentId);
}