package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentAllocationDetailResponse(
        UUID obligationId,
        String obligationNumber,
        BigDecimal allocatedAmount
) {
}