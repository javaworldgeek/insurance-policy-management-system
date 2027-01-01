package com.company.insurance.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PremiumCreditAllocationDetailResponse(
        UUID chargeObligationId,
        String chargeObligationNumber,
        BigDecimal allocatedAmount
) {}