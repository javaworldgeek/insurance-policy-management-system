package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.RiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RiskAssessmentRepository
        extends JpaRepository<RiskAssessment, UUID> {

    // Retrieve all assessments for an application in sequence order
    List<RiskAssessment> findByApplication_IdOrderByAssessmentNumberAsc(
            UUID applicationId
    );

    // Retrieve the latest assessment for an application
    Optional<RiskAssessment>
    findTopByApplication_IdOrderByAssessmentNumberDesc(
            UUID applicationId
    );

    // Retrieve assessments by outcome
    List<RiskAssessment> findByOutcomeIgnoreCase(String outcome);
}