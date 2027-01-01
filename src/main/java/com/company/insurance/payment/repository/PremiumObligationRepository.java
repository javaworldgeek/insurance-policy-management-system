package com.company.insurance.payment.repository;

import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.policy.entity.PolicyPeriod;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PremiumObligationRepository
        extends JpaRepository<PremiumObligation, UUID> {

    List<PremiumObligation> findByPolicyPeriodId(UUID policyPeriodId);

    List<PremiumObligation> findByPolicyPeriodIdAndStatus(
            UUID policyPeriodId,
            ObligationStatus status
    );

    Optional<PremiumObligation> findByObligationNumber(String obligationNumber);

    List<PremiumObligation> findByPolicyPeriodAndStatus(
            PolicyPeriod policyPeriod,
            ObligationStatus status
    );

    /**
     * Locks an individual premium obligation for update.
     *
     * Used to protect credit balances from concurrent allocation attempts.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT obligation
            FROM PremiumObligation obligation
            WHERE obligation.id = :obligationId
            """)
    Optional<PremiumObligation> findByIdForUpdate(
            @Param("obligationId") UUID obligationId
    );

    /**
     * Locks eligible premium obligations in FIFO order.
     *
     * Used during payment and premium credit allocation.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT obligation
            FROM PremiumObligation obligation
            WHERE obligation.policyPeriod.id = :policyPeriodId
              AND obligation.obligationType = :obligationType
              AND obligation.status IN :statuses
            ORDER BY obligation.dueDate ASC,
                     obligation.effectiveDate ASC,
                     obligation.createdAt ASC,
                     obligation.id ASC
            """)
    List<PremiumObligation> findObligationsForUpdate(
            @Param("policyPeriodId") UUID policyPeriodId,
            @Param("obligationType") ObligationType obligationType,
            @Param("statuses") List<ObligationStatus> statuses
    );
}