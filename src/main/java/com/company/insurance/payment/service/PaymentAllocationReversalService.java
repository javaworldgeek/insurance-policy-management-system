package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentAllocationReversalResponse;
import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PremiumObligationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentAllocationReversalService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final PaymentRepository paymentRepository;
    private final PremiumObligationRepository premiumObligationRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final ObligationBalanceService obligationBalanceService;

    public PaymentAllocationReversalService(
            PaymentRepository paymentRepository,
            PremiumObligationRepository premiumObligationRepository,
            PaymentAllocationRepository paymentAllocationRepository,
            ObligationBalanceService obligationBalanceService) {

        this.paymentRepository = paymentRepository;
        this.premiumObligationRepository = premiumObligationRepository;
        this.paymentAllocationRepository = paymentAllocationRepository;
        this.obligationBalanceService = obligationBalanceService;
    }

    @Transactional
    public PaymentAllocationReversalResponse reverseAllocation(
            UUID originalAllocationId,
            BigDecimal reversalAmount) {

        validateReversalAmount(reversalAmount);

        /*
         * Initial read identifies the payment and obligation.
         * No write lock is acquired at this stage.
         */
        PaymentAllocation initialAllocation =
                paymentAllocationRepository.findById(originalAllocationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Payment allocation not found: "
                                        + originalAllocationId));

        UUID paymentId = initialAllocation.getPayment().getId();

        UUID obligationId =
                initialAllocation.getPremiumObligation().getId();

        /*
         * Lock order:
         * 1. Payment
         * 2. Premium obligation
         * 3. Original allocation
         *
         * This follows the payment allocation locking order.
         */
        Payment payment =
                paymentRepository.findByIdForUpdate(paymentId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Payment not found: " + paymentId));

        PremiumObligation obligation =
                premiumObligationRepository.findByIdForUpdate(obligationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Premium obligation not found: " + obligationId));

        PaymentAllocation originalAllocation =
                paymentAllocationRepository
                        .findByIdForUpdate(originalAllocationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Payment allocation not found: "
                                        + originalAllocationId));

        validateOriginalAllocation(
                originalAllocation,
                payment,
                obligation);

        BigDecimal previouslyReversed =
                getPreviouslyReversedAmount(originalAllocationId);

        BigDecimal remainingReversibleAmount =
                originalAllocation.getAllocatedAmount()
                        .subtract(previouslyReversed);

        if (remainingReversibleAmount.compareTo(ZERO) < 0) {
            throw new IllegalStateException(
                    "Existing reversal history exceeds original allocation");
        }

        if (reversalAmount.compareTo(remainingReversibleAmount) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reversal amount exceeds remaining reversible amount. "
                            + "Remaining reversible amount: "
                            + remainingReversibleAmount);
        }

        /*
         * Append a new reversal entry.
         * Never modify or delete the original allocation.
         */
        PaymentAllocation reversal = new PaymentAllocation();

        reversal.setPayment(payment);
        reversal.setPremiumObligation(obligation);
        reversal.setAllocatedAmount(reversalAmount);
        reversal.setAllocationType(AllocationType.REVERSAL);
        reversal.setReversalOfAllocation(originalAllocation);

        PaymentAllocation savedReversal =
                paymentAllocationRepository.saveAndFlush(reversal);

        /*
         * Recalculate the obligation balance using the complete
         * allocation history, including the new reversal.
         */
        BigDecimal updatedOutstandingAmount =
                obligationBalanceService.getOutstandingAmount(obligation);

        updateObligationStatus(
                obligation,
                updatedOutstandingAmount);

        BigDecimal newRemainingReversibleAmount =
                remainingReversibleAmount.subtract(reversalAmount);

        return new PaymentAllocationReversalResponse(
                originalAllocation.getId(),
                savedReversal.getId(),
                payment.getId(),
                obligation.getId(),
                originalAllocation.getAllocatedAmount(),
                reversalAmount,
                newRemainingReversibleAmount,
                updatedOutstandingAmount);
    }

    private void validateReversalAmount(BigDecimal reversalAmount) {

        if (reversalAmount == null
                || reversalAmount.compareTo(ZERO) <= 0
                || reversalAmount.scale() > 2
                || reversalAmount.precision() > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reversal amount must be positive and have "
                            + "at most two decimal places");
        }
    }

    private void validateOriginalAllocation(
            PaymentAllocation originalAllocation,
            Payment payment,
            PremiumObligation obligation) {

        if (originalAllocation.getAllocationType()
                != AllocationType.ALLOCATION) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only original allocation entries can be reversed");
        }

        if (originalAllocation.getReversalOfAllocation() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reversal entry cannot itself be reversed");
        }

        if (!originalAllocation.getPayment().getId()
                .equals(payment.getId())) {

            throw new IllegalStateException(
                    "Payment reference changed during reversal");
        }

        if (!originalAllocation.getPremiumObligation().getId()
                .equals(obligation.getId())) {

            throw new IllegalStateException(
                    "Obligation reference changed during reversal");
        }

        if (originalAllocation.getAllocatedAmount() == null
                || originalAllocation.getAllocatedAmount()
                        .compareTo(ZERO) <= 0) {

            throw new IllegalStateException(
                    "Original allocation has an invalid amount");
        }
    }

    private BigDecimal getPreviouslyReversedAmount(
            UUID originalAllocationId) {

        List<PaymentAllocation> reversals =
                paymentAllocationRepository
                        .findByReversalOfAllocationId(originalAllocationId);

        BigDecimal totalReversed = ZERO;

        for (PaymentAllocation reversal : reversals) {

            if (reversal.getAllocationType() != AllocationType.REVERSAL) {
                throw new IllegalStateException(
                        "Invalid allocation reversal history");
            }

            if (reversal.getAllocatedAmount() == null
                    || reversal.getAllocatedAmount()
                            .compareTo(ZERO) <= 0) {

                throw new IllegalStateException(
                        "Invalid reversal amount in allocation history");
            }

            totalReversed =
                    totalReversed.add(reversal.getAllocatedAmount());
        }

        return totalReversed;
    }

    private void updateObligationStatus(
            PremiumObligation obligation,
            BigDecimal outstandingAmount) {

        /*
         * Preserve cancellation state.
         * A financial reversal does not reactivate a cancelled obligation.
         */
        if (obligation.getStatus() == ObligationStatus.CANCELLED) {
            return;
        }

        if (outstandingAmount.compareTo(ZERO) == 0) {
            obligation.setStatus(ObligationStatus.SETTLED);
        } else if (outstandingAmount.compareTo(
                obligation.getAmount()) < 0) {

            obligation.setStatus(ObligationStatus.PARTIALLY_SETTLED);
        } else {
            obligation.setStatus(ObligationStatus.OPEN);
        }
    }
}