package com.company.insurance.policy.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PremiumCalculationServiceTest {

    private PremiumCalculationService premiumCalculationService;

    @BeforeEach
    void setUp() {
        premiumCalculationService = new PremiumCalculationService();
    }

    @Test
    void shouldCalculatePremiumUsingProductRate() {

        BigDecimal premium = premiumCalculationService.calculate(
                new BigDecimal("1000000.00"),
                new BigDecimal("0.012500")
        );

        assertEquals(
                new BigDecimal("12500.00"),
                premium
        );
    }

    @Test
    void shouldRoundPremiumUsingHalfUp() {

        BigDecimal premium = premiumCalculationService.calculate(
                new BigDecimal("100.00"),
                new BigDecimal("0.012345")
        );

        assertEquals(
                new BigDecimal("1.23"),
                premium
        );
    }

    @Test
    void shouldRejectNullCoverageAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        null,
                        new BigDecimal("0.012500")
                )
        );
    }

    @Test
    void shouldRejectZeroCoverageAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        BigDecimal.ZERO,
                        new BigDecimal("0.012500")
                )
        );
    }

    @Test
    void shouldRejectNegativeCoverageAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        new BigDecimal("-100.00"),
                        new BigDecimal("0.012500")
                )
        );
    }

    @Test
    void shouldRejectNullPremiumRate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        new BigDecimal("1000000.00"),
                        null
                )
        );
    }

    @Test
    void shouldRejectZeroPremiumRate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        new BigDecimal("1000000.00"),
                        BigDecimal.ZERO
                )
        );
    }

    @Test
    void shouldRejectNegativePremiumRate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> premiumCalculationService.calculate(
                        new BigDecimal("1000000.00"),
                        new BigDecimal("-0.012500")
                )
        );
    }
}