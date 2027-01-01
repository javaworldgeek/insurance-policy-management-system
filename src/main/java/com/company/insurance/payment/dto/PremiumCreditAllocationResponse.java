package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PremiumCreditAllocationResponse(
        UUID creditObligationId,
        String creditObligationNumber,
        BigDecimal totalAllocatedAmount,
        BigDecimal remainingCreditAmount,
        List<PremiumCreditAllocationDetailResponse> allocations
) {}