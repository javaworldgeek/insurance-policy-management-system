package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyPeriodRepository
        extends JpaRepository<PolicyPeriod, UUID> {

    List<PolicyPeriod> findByPolicyIdOrderByTermNumberDesc(UUID policyId);

    Optional<PolicyPeriod> findByPolicyIdAndTermNumber(
            UUID policyId,
            Integer termNumber
    );

    Optional<PolicyPeriod> findByPolicyIdAndStatus(
            UUID policyId,
            String status
    );
}