package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PremiumCreditAllocationReversalResponse;
import com.company.insurance.payment.entity.CreditAllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.PremiumCreditAllocation;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PremiumCreditAllocationRepository;
import com.company.insurance.payment.repository.PremiumObligationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PremiumCreditAllocationReversalService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final PremiumObligationRepository premiumObligationRepository;
    private final PremiumCreditAllocationRepository
            premiumCreditAllocationRepository;
    private final ObligationBalanceService obligationBalanceService;

    public PremiumCreditAllocationReversalService(
            PremiumObligationRepository premiumObligationRepository,
            PremiumCreditAllocationRepository
                    premiumCreditAllocationRepository,
            ObligationBalanceService obligationBalanceService) {

        this.premiumObligationRepository = premiumObligationRepository;
        this.premiumCreditAllocationRepository =
                premiumCreditAllocationRepository;
        this.obligationBalanceService = obligationBalanceService;
    }

    @Transactional
    public PremiumCreditAllocationReversalResponse reverseAllocation(
            UUID originalAllocationId,
            BigDecimal reversalAmount) {

        validateReversalAmount(reversalAmount);

        PremiumCreditAllocation initialAllocation =
                premiumCreditAllocationRepository.findById(
                        originalAllocationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Premium credit allocation not found: "
                                        + originalAllocationId));

        UUID creditObligationId =
                initialAllocation.getCreditObligation().getId();

        UUID chargeObligationId =
                initialAllocation.getChargeObligation().getId();

        // Lock credit first, matching the existing credit allocation flow.
        PremiumObligation credit =
                premiumObligationRepository
                        .findByIdForUpdate(creditObligationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Credit obligation not found: "
                                        + creditObligationId));

        PremiumObligation charge =
                premiumObligationRepository
                        .findByIdForUpdate(chargeObligationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Charge obligation not found: "
                                        + chargeObligationId));

        PremiumCreditAllocation originalAllocation =
                premiumCreditAllocationRepository
                        .findByIdForUpdate(originalAllocationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Premium credit allocation not found: "
                                        + originalAllocationId));

        validateOriginalAllocation(
                originalAllocation,
                credit,
                charge);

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

        PremiumCreditAllocation reversal =
                new PremiumCreditAllocation();

        reversal.setCreditObligation(credit);
        reversal.setChargeObligation(charge);
        reversal.setAllocatedAmount(reversalAmount);
        reversal.setAllocationType(CreditAllocationType.REVERSAL);
        reversal.setReversalOfAllocation(originalAllocation);

        PremiumCreditAllocation savedReversal =
                premiumCreditAllocationRepository.saveAndFlush(reversal);

        BigDecimal updatedAvailableCreditAmount =
                obligationBalanceService.getAvailableCredit(credit);

        BigDecimal updatedOutstandingChargeAmount =
                obligationBalanceService.getOutstandingAmount(charge);

        updateChargeStatus(
                charge,
                updatedOutstandingChargeAmount);

        BigDecimal newRemainingReversibleAmount =
                remainingReversibleAmount.subtract(reversalAmount);

        return new PremiumCreditAllocationReversalResponse(
                originalAllocation.getId(),
                savedReversal.getId(),
                credit.getId(),
                charge.getId(),
                originalAllocation.getAllocatedAmount(),
                reversalAmount,
                newRemainingReversibleAmount,
                updatedAvailableCreditAmount,
                updatedOutstandingChargeAmount);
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
            PremiumCreditAllocation originalAllocation,
            PremiumObligation credit,
            PremiumObligation charge) {

        if (originalAllocation.getAllocationType()
                != CreditAllocationType.ALLOCATION) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only original credit allocation entries can be reversed");
        }

        if (originalAllocation.getReversalOfAllocation() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reversal entry cannot itself be reversed");
        }

        if (credit.getObligationType() != ObligationType.CREDIT) {
            throw new IllegalStateException(
                    "Original allocation does not reference a credit obligation");
        }

        if (charge.getObligationType() != ObligationType.CHARGE) {
            throw new IllegalStateException(
                    "Original allocation does not reference a charge obligation");
        }

        if (!originalAllocation.getCreditObligation().getId()
                .equals(credit.getId())) {

            throw new IllegalStateException(
                    "Credit obligation reference changed during reversal");
        }

        if (!originalAllocation.getChargeObligation().getId()
                .equals(charge.getId())) {

            throw new IllegalStateException(
                    "Charge obligation reference changed during reversal");
        }

        if (originalAllocation.getAllocatedAmount() == null
                || originalAllocation.getAllocatedAmount()
                        .compareTo(ZERO) <= 0) {

            throw new IllegalStateException(
                    "Original credit allocation has an invalid amount");
        }
    }

    private BigDecimal getPreviouslyReversedAmount(
            UUID originalAllocationId) {

        List<PremiumCreditAllocation> reversals =
                premiumCreditAllocationRepository
                        .findByReversalOfAllocationId(originalAllocationId);

        BigDecimal totalReversed = ZERO;

        for (PremiumCreditAllocation reversal : reversals) {

            if (reversal.getAllocationType()
                    != CreditAllocationType.REVERSAL) {

                throw new IllegalStateException(
                        "Invalid credit allocation reversal history");
            }

            if (reversal.getAllocatedAmount() == null
                    || reversal.getAllocatedAmount()
                            .compareTo(ZERO) <= 0) {

                throw new IllegalStateException(
                        "Invalid reversal amount in credit allocation history");
            }

            totalReversed =
                    totalReversed.add(reversal.getAllocatedAmount());
        }

        return totalReversed;
    }

    private void updateChargeStatus(
            PremiumObligation charge,
            BigDecimal outstandingAmount) {

        if (charge.getStatus() == ObligationStatus.CANCELLED) {
            return;
        }

        if (outstandingAmount.compareTo(ZERO) == 0) {
            charge.setStatus(ObligationStatus.SETTLED);
        } else if (outstandingAmount.compareTo(charge.getAmount()) < 0) {
            charge.setStatus(ObligationStatus.PARTIALLY_SETTLED);
        } else {
            charge.setStatus(ObligationStatus.OPEN);
        }
    }
}