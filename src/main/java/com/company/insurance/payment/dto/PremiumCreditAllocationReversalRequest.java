package com.company.insurance.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PremiumCreditAllocationReversalRequest(

        @NotNull(message = "Reversal amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Reversal amount must be greater than zero"
        )
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Reversal amount must have at most two decimal places"
        )
        BigDecimal reversalAmount

) {}