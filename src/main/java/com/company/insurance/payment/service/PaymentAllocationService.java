package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentAllocationDetailResponse;
import com.company.insurance.payment.dto.PaymentAllocationResponse;
import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PaymentStatus;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PaymentRepository;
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
public class PaymentAllocationService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private static final List<ObligationStatus> ALLOCATABLE_STATUSES =
            List.of(
                    ObligationStatus.OPEN,
                    ObligationStatus.PARTIALLY_SETTLED
            );

    private final PaymentRepository paymentRepository;
    private final PremiumObligationRepository premiumObligationRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final ObligationBalanceService obligationBalanceService;

    public PaymentAllocationService(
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
    public PaymentAllocationResponse allocatePayment(UUID paymentId) {

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found: " + paymentId
                ));

        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only successfully collected payments can be allocated"
            );
        }

        BigDecimal availablePayment =
                obligationBalanceService.getAvailablePayment(payment);

        if (availablePayment.compareTo(ZERO) <= 0) {
            return buildResponse(
                    payment,
                    ZERO,
                    ZERO,
                    List.of()
            );
        }

        List<PremiumObligation> obligations =
                premiumObligationRepository.findObligationsForUpdate(
                        payment.getPolicyPeriod().getId(),
                        ObligationType.CHARGE,
                        ALLOCATABLE_STATUSES
                );

        List<PaymentAllocation> newAllocations = new ArrayList<>();

        BigDecimal remainingPayment = availablePayment;
        BigDecimal totalAllocated = ZERO;

        List<PaymentAllocationDetailResponse> allocationDetails =
                new ArrayList<>();

        for (PremiumObligation obligation : obligations) {

            if (remainingPayment.compareTo(ZERO) <= 0) {
                break;
            }

            validateCurrency(payment, obligation);

            BigDecimal outstandingAmount =
                    obligationBalanceService.getOutstandingAmount(obligation);

            if (outstandingAmount.compareTo(ZERO) <= 0) {
                continue;
            }

            BigDecimal allocationAmount =
                    remainingPayment.min(outstandingAmount);

            PaymentAllocation allocation = new PaymentAllocation();

            allocation.setPayment(payment);
            allocation.setPremiumObligation(obligation);
            allocation.setAllocatedAmount(allocationAmount);
            allocation.setAllocationType(AllocationType.ALLOCATION);

            newAllocations.add(allocation);

            allocationDetails.add(
                    new PaymentAllocationDetailResponse(
                            obligation.getId(),
                            obligation.getObligationNumber(),
                            allocationAmount
                    )
            );

            remainingPayment =
                    remainingPayment.subtract(allocationAmount);

            totalAllocated =
                    totalAllocated.add(allocationAmount);
        }

        if (!newAllocations.isEmpty()) {

            paymentAllocationRepository.saveAllAndFlush(newAllocations);

            updateObligationStatuses(obligations);
        }

        return buildResponse(
                payment,
                totalAllocated,
                remainingPayment,
                allocationDetails
        );
    }

    private void validateCurrency(
            Payment payment,
            PremiumObligation obligation) {

        if (!payment.getCurrency().equals(obligation.getCurrency())) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Payment and premium obligation currencies do not match: "
                            + obligation.getObligationNumber()
            );
        }
    }

    private void updateObligationStatuses(
        List<PremiumObligation> affectedObligations) {

        for (PremiumObligation obligation : affectedObligations) {

            BigDecimal outstanding =
                    obligationBalanceService.getOutstandingAmount(obligation);

            if (outstanding.compareTo(ZERO) == 0) {
                obligation.setStatus(ObligationStatus.SETTLED);
            } else if (outstanding.compareTo(obligation.getAmount()) < 0) {
                obligation.setStatus(ObligationStatus.PARTIALLY_SETTLED);
            } else {
                obligation.setStatus(ObligationStatus.OPEN);
            }
        }
    }

    private PaymentAllocationResponse buildResponse(
            Payment payment,
            BigDecimal totalAllocated,
            BigDecimal unallocatedAmount,
            List<PaymentAllocationDetailResponse> details) {

        return new PaymentAllocationResponse(
                payment.getId(),
                payment.getPaymentNumber(),
                totalAllocated,
                unallocatedAmount,
                List.copyOf(details)
        );
    }
}