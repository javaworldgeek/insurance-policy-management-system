package com.company.insurance.payment.service;

import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.CreditAllocationType;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PremiumCreditAllocation;
import com.company.insurance.payment.entity.PremiumObligation;

import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PremiumCreditAllocationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ObligationBalanceService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final PaymentAllocationRepository paymentAllocationRepository;
    private final PremiumCreditAllocationRepository premiumCreditAllocationRepository;

    public ObligationBalanceService(
            PaymentAllocationRepository paymentAllocationRepository,
            PremiumCreditAllocationRepository premiumCreditAllocationRepository) {

        this.paymentAllocationRepository = paymentAllocationRepository;
        this.premiumCreditAllocationRepository = premiumCreditAllocationRepository;
    }

    public BigDecimal getOutstandingAmount(PremiumObligation obligation) {

        validateObligationType(obligation, ObligationType.CHARGE);

        BigDecimal paymentAllocated =
                getNetPaymentAllocationsForObligation(obligation.getId());

        BigDecimal creditAllocated =
                getNetCreditAllocationsForCharge(obligation.getId());

        BigDecimal outstanding = obligation.getAmount()
                .subtract(paymentAllocated)
                .subtract(creditAllocated);

        return outstanding.max(ZERO);
    }

    public BigDecimal getAvailableCredit(PremiumObligation obligation) {

        validateObligationType(obligation, ObligationType.CREDIT);

        BigDecimal allocated =
                getNetCreditAllocationsForCredit(obligation.getId());

        BigDecimal available = obligation.getAmount().subtract(allocated);

        return available.max(ZERO);
    }

    public BigDecimal getAvailablePayment(Payment payment) {

        BigDecimal allocated =
                getNetPaymentAllocationsForPayment(payment.getId());

        BigDecimal available = payment.getAmount().subtract(allocated);

        return available.max(ZERO);
    }

    public BigDecimal getNetPaymentAllocationsForPayment(UUID paymentId) {

        List<PaymentAllocation> allocations =
                paymentAllocationRepository.findByPaymentId(paymentId);

        return allocations.stream()
                .map(this::getSignedPaymentAllocationAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    public BigDecimal getNetPaymentAllocationsForObligation(UUID obligationId) {

        List<PaymentAllocation> allocations =
                paymentAllocationRepository.findByPremiumObligationId(obligationId);

        return allocations.stream()
                .map(this::getSignedPaymentAllocationAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    public BigDecimal getNetCreditAllocationsForCredit(UUID creditObligationId) {

        List<PremiumCreditAllocation> allocations =
                premiumCreditAllocationRepository
                        .findByCreditObligationId(creditObligationId);

        return allocations.stream()
                .map(this::getSignedCreditAllocationAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    public BigDecimal getNetCreditAllocationsForCharge(UUID chargeObligationId) {

        List<PremiumCreditAllocation> allocations =
                premiumCreditAllocationRepository
                        .findByChargeObligationId(chargeObligationId);

        return allocations.stream()
                .map(this::getSignedCreditAllocationAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal getSignedPaymentAllocationAmount(
            PaymentAllocation allocation) {

        return allocation.getAllocationType() == AllocationType.REVERSAL
                ? allocation.getAllocatedAmount().negate()
                : allocation.getAllocatedAmount();
    }

    private BigDecimal getSignedCreditAllocationAmount(
            PremiumCreditAllocation allocation) {

        return allocation.getAllocationType() == CreditAllocationType.REVERSAL
                ? allocation.getAllocatedAmount().negate()
                : allocation.getAllocatedAmount();
    }

    private void validateObligationType(
            PremiumObligation obligation,
            ObligationType expectedType) {

        if (obligation == null) {
            throw new IllegalArgumentException("Premium obligation is required");
        }

        if (obligation.getObligationType() != expectedType) {
            throw new IllegalArgumentException(
                    "Expected obligation type: " + expectedType
            );
        }
    }
}