
package com.company.insurance.policy.exception;

import java.util.UUID;

public class PolicyApplicationNotFoundException
        extends RuntimeException {

    public PolicyApplicationNotFoundException(UUID applicationId) {
        super("Policy application not found with ID: " + applicationId);
    }
}
