package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentCollectionResultRequest;
import com.company.insurance.payment.dto.PaymentRequest;
import com.company.insurance.payment.dto.PaymentResponse;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentCollectionSource;
import com.company.insurance.payment.entity.PaymentStatus;
import com.company.insurance.payment.entity.PaymentStatusHistory;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PaymentStatusHistoryRepository;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.repository.PolicyPeriodRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentStatusHistoryRepository paymentStatusHistoryRepository;
    private final PolicyPeriodRepository policyPeriodRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentStatusHistoryRepository paymentStatusHistoryRepository,
            PolicyPeriodRepository policyPeriodRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.paymentStatusHistoryRepository = paymentStatusHistoryRepository;
        this.policyPeriodRepository = policyPeriodRepository;
    }

    @Transactional
    public PaymentResponse recordManualPayment(PaymentRequest request) {

        PolicyPeriod policyPeriod = policyPeriodRepository
                .findById(request.getPolicyPeriodId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Policy period not found: " + request.getPolicyPeriodId()
                ));

        Long sequence = paymentRepository.getNextPaymentNumberSequence();

        String paymentNumber = String.format(
                "PAY-%d-%06d",
                LocalDate.now().getYear(),
                sequence
        );

        Payment payment = new Payment();
        payment.setPaymentNumber(paymentNumber);
        payment.setPolicyPeriod(policyPeriod);
        payment.setCollectionSource(PaymentCollectionSource.MANUAL);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setAmount(request.getAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setExternalReference(request.getExternalReference());

        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        createStatusHistory(
                savedPayment,
                null,
                PaymentStatus.INITIATED,
                request.getRemarks() != null
                        ? request.getRemarks()
                        : "Manual payment recorded"
        );

        return new PaymentResponse(savedPayment);
    }

    @Transactional
    public PaymentResponse processCollectionResult(
            UUID paymentId,
            PaymentCollectionResultRequest request
    ) {

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found: " + paymentId
                ));

        PaymentStatus requestedStatus = request.getStatus();

        validateCollectionResult(requestedStatus);

        PaymentStatus currentStatus = payment.getStatus();

        // Repeated identical result: no duplicate history entry.
        if (currentStatus == requestedStatus) {
            return new PaymentResponse(payment);
        }

        validateTransition(currentStatus, requestedStatus);

        payment.setStatus(requestedStatus);

        if (requestedStatus == PaymentStatus.SUCCEEDED) {
            payment.setReceivedAt(LocalDateTime.now());
        }

        // Payment update and history creation share one transaction.
        paymentRepository.saveAndFlush(payment);

        createStatusHistory(
                payment,
                currentStatus,
                requestedStatus,
                request.getRemarks() != null
                        ? request.getRemarks()
                        : "Payment collection status updated"
        );

        return new PaymentResponse(payment);
    }

    private void validateCollectionResult(PaymentStatus status) {

        if (status != PaymentStatus.PENDING
                && status != PaymentStatus.SUCCEEDED
                && status != PaymentStatus.FAILED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Collection result must be PENDING, SUCCEEDED or FAILED"
            );
        }
    }

    private void validateTransition(
            PaymentStatus currentStatus,
            PaymentStatus requestedStatus
    ) {

        boolean allowed =
                (currentStatus == PaymentStatus.INITIATED
                        && (requestedStatus == PaymentStatus.PENDING
                        || requestedStatus == PaymentStatus.SUCCEEDED
                        || requestedStatus == PaymentStatus.FAILED))
                ||
                (currentStatus == PaymentStatus.PENDING
                        && (requestedStatus == PaymentStatus.SUCCEEDED
                        || requestedStatus == PaymentStatus.FAILED));

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid payment status transition: "
                            + currentStatus + " -> " + requestedStatus
            );
        }
    }

    private void createStatusHistory(
            Payment payment,
            PaymentStatus previousStatus,
            PaymentStatus newStatus,
            String remarks
    ) {

        PaymentStatusHistory history = new PaymentStatusHistory();
        history.setPayment(payment);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy("SYSTEM");
        history.setRemarks(remarks);

        paymentStatusHistoryRepository.save(history);
    }
}