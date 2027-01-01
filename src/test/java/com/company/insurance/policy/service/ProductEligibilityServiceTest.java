
package com.company.insurance.policy.service;

import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.exception.ProductEligibilityException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ProductEligibilityServiceTest {

    private ProductEligibilityService productEligibilityService;

    private InsuranceProduct insuranceProduct;

    private LocalDate requestedStartDate;
    private LocalDate requestedEndDate;

    private BigDecimal requestedCoverageAmount;

    @BeforeEach
    void setUp() {

        productEligibilityService = new ProductEligibilityService();

        insuranceProduct = new InsuranceProduct();

        insuranceProduct.setProductCode("MOTOR-COMP");
        insuranceProduct.setProductName(
                "Comprehensive Motor Insurance"
        );

        insuranceProduct.setActive(true);

        insuranceProduct.setMinimumCoverageAmount(
                new BigDecimal("100000.00")
        );

        insuranceProduct.setMaximumCoverageAmount(
                new BigDecimal("10000000.00")
        );

        insuranceProduct.setEffectiveFrom(
                LocalDate.of(2026, 1, 1)
        );

        insuranceProduct.setEffectiveTo(null);

        requestedStartDate = LocalDate.of(2027, 1, 1);
        requestedEndDate = LocalDate.of(2027, 12, 31);

        requestedCoverageAmount =
                new BigDecimal("500000.00");
    }

    // Helper method

    private void validateEligibility() {

        productEligibilityService.validateEligibility(
                insuranceProduct,
                requestedStartDate,
                requestedEndDate,
                requestedCoverageAmount
        );
    }

    // 1. Eligible product

    @Test
    void shouldAcceptEligibleProduct() {

        assertDoesNotThrow(this::validateEligibility);
    }

    // 2. Inactive product

    @Test
    void shouldRejectInactiveProduct() {

        insuranceProduct.setActive(false);

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Insurance product is inactive"
        ));
    }

    // 3. Requested start date before effective date

    @Test
    void shouldRejectStartDateBeforeEffectiveDate() {

        requestedStartDate = LocalDate.of(2025, 12, 31);

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "before the product effective date"
        ));
    }

    // 4. Requested end date after product expiry

    @Test
    void shouldRejectEndDateAfterExpiryDate() {

        insuranceProduct.setEffectiveTo(
                LocalDate.of(2027, 6, 30)
        );

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Requested end date is after the product expiry date"
        ));
    }

    // 5. Requested coverage below minimum

    @Test
    void shouldRejectCoverageBelowMinimum() {

        requestedCoverageAmount =
                new BigDecimal("50000.00");

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "below the minimum allowed coverage amount"
        ));
    }

    // 6. Requested coverage above maximum

    @Test
    void shouldRejectCoverageAboveMaximum() {

        requestedCoverageAmount =
                new BigDecimal("15000000.00");

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "exceeds the maximum allowed coverage amount"
        ));
    }

    // 7. Start date exactly on effective date

    @Test
    void shouldAcceptStartDateOnEffectiveDate() {

        requestedStartDate = LocalDate.of(2026, 1, 1);
        requestedEndDate = LocalDate.of(2026, 12, 31);

        assertDoesNotThrow(this::validateEligibility);
    }

    // 8. Coverage exactly at minimum

    @Test
    void shouldAcceptCoverageEqualToMinimum() {

        requestedCoverageAmount =
                new BigDecimal("100000.00");

        assertDoesNotThrow(this::validateEligibility);
    }

    // 9. Coverage exactly at maximum

    @Test
    void shouldAcceptCoverageEqualToMaximum() {

        requestedCoverageAmount =
                new BigDecimal("10000000.00");

        assertDoesNotThrow(this::validateEligibility);
    }

    // 10. Requested end date exactly on product expiry date

    @Test
    void shouldAcceptEndDateOnExpiryDate() {

        insuranceProduct.setEffectiveTo(
                LocalDate.of(2027, 12, 31)
        );

        requestedEndDate = LocalDate.of(2027, 12, 31);

        assertDoesNotThrow(this::validateEligibility);
    }

    // 11. Null requested start date

    @Test
    void shouldRejectNullStartDate() {

        requestedStartDate = null;

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Requested start date and end date are required"
        ));
    }

    // 12. Null requested end date

    @Test
    void shouldRejectNullEndDate() {

        requestedEndDate = null;

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Requested start date and end date are required"
        ));
    }

    // 13. End date equal to start date

    @Test
    void shouldRejectEndDateEqualToStartDate() {

        requestedEndDate = requestedStartDate;

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Requested end date must be after the requested start date"
        ));
    }

    // 14. End date before start date

    @Test
    void shouldRejectEndDateBeforeStartDate() {

        requestedEndDate = LocalDate.of(2026, 12, 31);

        ProductEligibilityException exception = assertThrows(
                ProductEligibilityException.class,
                this::validateEligibility
        );

        assertTrue(exception.getMessage().contains(
                "Requested end date must be after the requested start date"
        ));
    }
}
