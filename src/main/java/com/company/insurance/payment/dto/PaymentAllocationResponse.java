package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PaymentAllocationResponse(
        UUID paymentId,
        String paymentNumber,
        BigDecimal totalAllocatedAmount,
        BigDecimal unallocatedAmount,
        List<PaymentAllocationDetailResponse> allocations
) {
}