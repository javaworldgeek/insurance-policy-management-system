package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PremiumCreditAllocationDetailResponse;
import com.company.insurance.payment.dto.PremiumCreditAllocationResponse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PremiumCreditAllocationService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private static final List<ObligationStatus> ELIGIBLE_STATUSES =
            List.of(
                    ObligationStatus.OPEN,
                    ObligationStatus.PARTIALLY_SETTLED
            );

    private final PremiumObligationRepository premiumObligationRepository;
    private final PremiumCreditAllocationRepository premiumCreditAllocationRepository;
    private final ObligationBalanceService obligationBalanceService;

    public PremiumCreditAllocationService(
            PremiumObligationRepository premiumObligationRepository,
            PremiumCreditAllocationRepository premiumCreditAllocationRepository,
            ObligationBalanceService obligationBalanceService) {

        this.premiumObligationRepository = premiumObligationRepository;
        this.premiumCreditAllocationRepository =
                premiumCreditAllocationRepository;
        this.obligationBalanceService = obligationBalanceService;
    }

    @Transactional
    public PremiumCreditAllocationResponse allocateCredit(UUID creditObligationId) {

        PremiumObligation credit =
                premiumObligationRepository.findByIdForUpdate(creditObligationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Premium credit obligation not found: "
                                        + creditObligationId));

        validateCreditObligation(credit);

        BigDecimal availableCredit =
                obligationBalanceService.getAvailableCredit(credit);

        if (availableCredit.compareTo(ZERO) <= 0) {
            return buildResponse(
                    credit,
                    ZERO,
                    availableCredit,
                    List.of());
        }

        UUID policyPeriodId = credit.getPolicyPeriod().getId();

        List<PremiumObligation> charges =
                premiumObligationRepository.findObligationsForUpdate(
                        policyPeriodId,
                        ObligationType.CHARGE,
                        ELIGIBLE_STATUSES);

        BigDecimal remainingCredit = availableCredit;
        BigDecimal totalAllocated = ZERO;

        List<PremiumCreditAllocationDetailResponse> details =
                new ArrayList<>();

        List<PremiumObligation> affectedCharges =
                new ArrayList<>();

        for (PremiumObligation charge : charges) {

            if (remainingCredit.compareTo(ZERO) <= 0) {
                break;
            }

            validateChargeCompatibility(credit, charge);

            BigDecimal outstanding =
                    obligationBalanceService.getOutstandingAmount(charge);

            if (outstanding.compareTo(ZERO) <= 0) {
                continue;
            }

            BigDecimal allocationAmount =
                    remainingCredit.min(outstanding);

            PremiumCreditAllocation allocation =
                    new PremiumCreditAllocation();

            allocation.setCreditObligation(credit);
            allocation.setChargeObligation(charge);
            allocation.setAllocatedAmount(allocationAmount);
            allocation.setAllocationType(CreditAllocationType.ALLOCATION);

            premiumCreditAllocationRepository.save(allocation);

            details.add(new PremiumCreditAllocationDetailResponse(
                    charge.getId(),
                    charge.getObligationNumber(),
                    allocationAmount));

            affectedCharges.add(charge);

            totalAllocated = totalAllocated.add(allocationAmount);
            remainingCredit = remainingCredit.subtract(allocationAmount);
        }

        premiumCreditAllocationRepository.flush();

        updateAffectedChargeStatuses(affectedCharges);

        return buildResponse(
                credit,
                totalAllocated,
                remainingCredit,
                details);
    }

    private void validateCreditObligation(PremiumObligation credit) {

        if (credit.getObligationType() != ObligationType.CREDIT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only CREDIT obligations can be allocated");
        }

        if (credit.getStatus() == ObligationStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cancelled credit obligations cannot be allocated");
        }
    }

    private void validateChargeCompatibility(
            PremiumObligation credit,
            PremiumObligation charge) {

        if (!credit.getPolicyPeriod().getId()
                .equals(charge.getPolicyPeriod().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Credit and charge must belong to the same policy period");
        }

        if (!credit.getCurrency().equals(charge.getCurrency())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Credit and charge currencies must match");
        }
    }

    private void updateAffectedChargeStatuses(
            List<PremiumObligation> affectedCharges) {

        for (PremiumObligation charge : affectedCharges) {

            BigDecimal outstanding =
                    obligationBalanceService.getOutstandingAmount(charge);

            if (outstanding.compareTo(ZERO) == 0) {
                charge.setStatus(ObligationStatus.SETTLED);
            } else {
                charge.setStatus(ObligationStatus.PARTIALLY_SETTLED);
            }
        }
    }

    private PremiumCreditAllocationResponse buildResponse(
            PremiumObligation credit,
            BigDecimal totalAllocated,
            BigDecimal remainingCredit,
            List<PremiumCreditAllocationDetailResponse> details) {

        return new PremiumCreditAllocationResponse(
                credit.getId(),
                credit.getObligationNumber(),
                totalAllocated,
                remainingCredit,
                details);
    }
}