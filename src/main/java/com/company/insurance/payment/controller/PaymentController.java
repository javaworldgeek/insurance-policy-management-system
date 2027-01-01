package com.company.insurance.payment.controller;

import com.company.insurance.payment.dto.PaymentAllocationReversalRequest;
import com.company.insurance.payment.dto.PaymentAllocationReversalResponse;
import com.company.insurance.payment.dto.PaymentAllocationResponse;
import com.company.insurance.payment.dto.PaymentCollectionResultRequest;
import com.company.insurance.payment.dto.PaymentRequest;
import com.company.insurance.payment.dto.PaymentResponse;
import com.company.insurance.payment.service.IdempotentPaymentService;
import com.company.insurance.payment.service.PaymentAllocationReversalService;
import com.company.insurance.payment.service.PaymentAllocationService;
import com.company.insurance.payment.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Payment management APIs")
public class PaymentController {

    private final PaymentService paymentService;
    private final IdempotentPaymentService idempotentPaymentService;
    private final PaymentAllocationService paymentAllocationService;
    private final PaymentAllocationReversalService
            paymentAllocationReversalService;

    public PaymentController(
            PaymentService paymentService,
            IdempotentPaymentService idempotentPaymentService,
            PaymentAllocationService paymentAllocationService,
            PaymentAllocationReversalService paymentAllocationReversalService) {

        this.paymentService = paymentService;
        this.idempotentPaymentService = idempotentPaymentService;
        this.paymentAllocationService = paymentAllocationService;
        this.paymentAllocationReversalService =
                paymentAllocationReversalService;
    }

    @PostMapping
    @Operation(summary = "Record a manual payment")
    public ResponseEntity<PaymentResponse> recordManualPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader(
                    value = "Idempotency-Key",
                    required = false) String idempotencyKey) {

        PaymentResponse response;

        if (idempotencyKey == null) {
            response = paymentService.recordManualPayment(request);
        } else {
            response = idempotentPaymentService.recordManualPayment(
                    request,
                    idempotencyKey);
        }

        return ResponseEntity
                .created(URI.create("/api/v1/payments/" + response.getId()))
                .body(response);
    }

    @PostMapping("/{paymentId}/collection-result")
    @Operation(summary = "Process a payment collection result")
    public ResponseEntity<PaymentResponse> processCollectionResult(
            @PathVariable UUID paymentId,
            @Valid @RequestBody PaymentCollectionResultRequest request) {

        PaymentResponse response =
                paymentService.processCollectionResult(paymentId, request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{paymentId}/allocate")
    @Operation(
            summary = "Allocate a successful payment against premium obligations"
    )
    public ResponseEntity<PaymentAllocationResponse> allocatePayment(
            @PathVariable UUID paymentId) {

        PaymentAllocationResponse response =
                paymentAllocationService.allocatePayment(paymentId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/allocations/{allocationId}/reversal")
    @Operation(
            summary = "Reverse a payment allocation",
            description = "Creates an append-only reversal entry for "
                    + "an existing payment allocation"
    )
    public ResponseEntity<PaymentAllocationReversalResponse> reverseAllocation(
            @PathVariable UUID allocationId,
            @Valid @RequestBody PaymentAllocationReversalRequest request) {

        PaymentAllocationReversalResponse response =
                paymentAllocationReversalService.reverseAllocation(
                        allocationId,
                        request.reversalAmount());

        return ResponseEntity.ok(response);
    }
}