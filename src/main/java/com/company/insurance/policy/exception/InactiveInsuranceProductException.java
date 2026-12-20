package com.company.insurance.policy.exception;

import java.util.UUID;

public class InactiveInsuranceProductException extends RuntimeException {

    public InactiveInsuranceProductException(UUID productId) {
        super("Insurance product is inactive with ID: " + productId);
    }
}