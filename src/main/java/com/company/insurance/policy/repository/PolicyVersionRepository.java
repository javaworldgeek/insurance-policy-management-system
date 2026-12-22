package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyVersionRepository
        extends JpaRepository<PolicyVersion, UUID> {

    List<PolicyVersion> findByPolicyPeriodIdOrderByVersionNumberAsc(
            UUID policyPeriodId
    );

    Optional<PolicyVersion> findByPolicyPeriodIdAndVersionNumber(
            UUID policyPeriodId,
            Integer versionNumber
    );

    List<PolicyVersion> findByTransactionId(UUID transactionId);

    Optional<PolicyVersion> findTopByPolicyPeriodIdOrderByVersionNumberDesc(
            UUID policyPeriodId
    );
}