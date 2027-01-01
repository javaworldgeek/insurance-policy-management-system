package com.company.insurance.payment.repository;

import com.company.insurance.payment.entity.PremiumCreditAllocation;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PremiumCreditAllocationRepository
        extends JpaRepository<PremiumCreditAllocation, UUID> {

    List<PremiumCreditAllocation> findByCreditObligationId(
            UUID creditObligationId);

    List<PremiumCreditAllocation> findByChargeObligationId(
            UUID chargeObligationId);

    List<PremiumCreditAllocation> findByReversalOfAllocationId(
            UUID allocationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT allocation
            FROM PremiumCreditAllocation allocation
            WHERE allocation.id = :allocationId
            """)
    Optional<PremiumCreditAllocation> findByIdForUpdate(
            @Param("allocationId") UUID allocationId);
}