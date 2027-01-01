package com.company.insurance.policy.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PremiumCalculationService {

    private static final int PREMIUM_SCALE = 2;

    private static final RoundingMode ROUNDING_MODE =
            RoundingMode.HALF_UP;

    public BigDecimal calculate(
            BigDecimal coverageAmount,
            BigDecimal premiumRate
    ) {

        if (coverageAmount == null || coverageAmount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Coverage amount must be greater than zero"
            );
        }

        if (premiumRate == null || premiumRate.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Premium rate must be greater than zero"
            );
        }

        return coverageAmount
                .multiply(premiumRate)
                .setScale(PREMIUM_SCALE, ROUNDING_MODE);
    }
}