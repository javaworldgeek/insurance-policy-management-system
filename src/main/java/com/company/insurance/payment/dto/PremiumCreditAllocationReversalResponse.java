package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PremiumCreditAllocationReversalResponse(
        UUID originalAllocationId,
        UUID reversalAllocationId,
        UUID creditObligationId,
        UUID chargeObligationId,
        BigDecimal originalAllocatedAmount,
        BigDecimal reversedAmount,
        BigDecimal remainingReversibleAmount,
        BigDecimal updatedAvailableCreditAmount,
        BigDecimal updatedOutstandingChargeAmount
) {}