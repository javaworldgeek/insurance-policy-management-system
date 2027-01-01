package com.company.insurance.payment.repository;

import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentStatus;
import com.company.insurance.policy.entity.PolicyPeriod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByPolicyPeriodId(UUID policyPeriodId);

    List<Payment> findByPolicyPeriodIdAndStatus(
            UUID policyPeriodId,
            PaymentStatus status
    );

    Optional<Payment> findByPaymentNumber(String paymentNumber);

    List<Payment> findByPolicyPeriodAndStatus(
            PolicyPeriod policyPeriod,
            PaymentStatus status
    );

    List<Payment> findAllByExternalReference(String externalReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :paymentId")
    Optional<Payment> findByIdForUpdate(
            @Param("paymentId") UUID paymentId
    );

    @Query(
            value = "SELECT nextval('public.payment_number_seq')",
            nativeQuery = true
    )
    Long getNextPaymentNumberSequence();
}