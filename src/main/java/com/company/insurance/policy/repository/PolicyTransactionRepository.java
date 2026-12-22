package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyTransactionRepository
        extends JpaRepository<PolicyTransaction, UUID> {

    List<PolicyTransaction> findByPolicyIdOrderByCreatedAtDesc(
            UUID policyId
    );

    Optional<PolicyTransaction> findByTransactionNumber(
            String transactionNumber
    );

    List<PolicyTransaction> findByPolicyIdAndTransactionTypeOrderByCreatedAtDesc(
            UUID policyId,
            String transactionType
    );

    boolean existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
            UUID sourcePeriodId,
            String status,
            LocalDate effectiveDate
    );
}