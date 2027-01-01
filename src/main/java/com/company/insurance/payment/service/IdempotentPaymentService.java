package com.company.insurance.payment.service;

import com.company.insurance.payment.dto.PaymentRequest;
import com.company.insurance.payment.dto.PaymentResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdempotentPaymentService {

    private static final String OPERATION_TYPE = "MANUAL_PAYMENT";

    private final IdempotencyService idempotencyService;
    private final PaymentService paymentService;

    public IdempotentPaymentService(
            IdempotencyService idempotencyService,
            PaymentService paymentService) {

        this.idempotencyService = idempotencyService;
        this.paymentService = paymentService;
    }

    @Transactional
    public PaymentResponse recordManualPayment(
            PaymentRequest request,
            String idempotencyKey) {

        return idempotencyService.execute(
                OPERATION_TYPE,
                idempotencyKey,
                request,
                PaymentResponse.class,
                () -> paymentService.recordManualPayment(request)
        );
    }
}