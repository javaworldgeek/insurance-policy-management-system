package com.company.insurance.policy.service;

import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.exception.ProductEligibilityException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class ProductEligibilityService {

    public void validateEligibility(
            InsuranceProduct product,
            LocalDate requestedStartDate,
            LocalDate requestedEndDate,
            BigDecimal requestedCoverageAmount) {

        // 1. Validate requested policy term
        if (requestedStartDate == null || requestedEndDate == null) {
            throw new ProductEligibilityException(
                    "Requested start date and end date are required"
            );
        }

        if (!requestedEndDate.isAfter(requestedStartDate)) {
            throw new ProductEligibilityException(
                    "Requested end date must be after the requested start date"
            );
        }

        // 2. Validate product active status
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new ProductEligibilityException(
                    "Insurance product is inactive: "
                            + product.getProductCode()
            );
        }

        // 3. Validate effective start date
        if (requestedStartDate.isBefore(product.getEffectiveFrom())) {
            throw new ProductEligibilityException(
                    "Requested start date is before the product effective date: "
                            + product.getEffectiveFrom()
            );
        }

        // 4. Validate effective end date, if configured
        LocalDate effectiveTo = product.getEffectiveTo();

        if (effectiveTo != null
                && requestedEndDate.isAfter(effectiveTo)) {

            throw new ProductEligibilityException(
                    "Requested end date is after the product expiry date: "
                            + effectiveTo
            );
        }

        // 5. Validate minimum coverage
        if (requestedCoverageAmount.compareTo(
                product.getMinimumCoverageAmount()) < 0) {

            throw new ProductEligibilityException(
                    "Requested coverage amount "
                            + requestedCoverageAmount
                            + " is below the minimum allowed coverage amount "
                            + product.getMinimumCoverageAmount()
            );
        }

        // 6. Validate maximum coverage
        if (requestedCoverageAmount.compareTo(
                product.getMaximumCoverageAmount()) > 0) {

            throw new ProductEligibilityException(
                    "Requested coverage amount "
                            + requestedCoverageAmount
                            + " exceeds the maximum allowed coverage amount "
                            + product.getMaximumCoverageAmount()
            );
        }
    }
}