package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentAllocationReversalResponse(
        UUID originalAllocationId,
        UUID reversalAllocationId,
        UUID paymentId,
        UUID premiumObligationId,
        BigDecimal originalAllocatedAmount,
        BigDecimal reversedAmount,
        BigDecimal remainingReversibleAmount,
        BigDecimal updatedOutstandingAmount
) {}