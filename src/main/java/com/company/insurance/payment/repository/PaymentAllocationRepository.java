package com.company.insurance.payment.repository;

import com.company.insurance.payment.entity.PaymentAllocation;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentAllocationRepository
        extends JpaRepository<PaymentAllocation, UUID> {

    List<PaymentAllocation> findByPaymentId(UUID paymentId);

    List<PaymentAllocation> findByPremiumObligationId(
            UUID premiumObligationId);

    List<PaymentAllocation> findByReversalOfAllocationId(
            UUID allocationId);

    /**
     * Locks an original allocation before processing its reversal.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT allocation
            FROM PaymentAllocation allocation
            WHERE allocation.id = :allocationId
            """)
    Optional<PaymentAllocation> findByIdForUpdate(
            @Param("allocationId") UUID allocationId);
}