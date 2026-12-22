package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT pp
        FROM PolicyPeriod pp
        WHERE pp.policy.id = :policyId
        AND pp.status = :status
        """)
    Optional<PolicyPeriod> findByPolicyIdAndStatusForUpdate(
            @Param("policyId") UUID policyId,
            @Param("status") String status
    );
}