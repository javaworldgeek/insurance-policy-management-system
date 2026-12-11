
package com.company.insurance.policy.exception;

import java.util.UUID;

public class InsuranceProductNotFoundException
        extends RuntimeException {

    public InsuranceProductNotFoundException(UUID productId) {
        super("Insurance product not found with ID: " + productId);
    }
}