package com.company.insurance.payment.exception;

import java.util.UUID;

public class PaymentPolicyPeriodNotFoundException extends RuntimeException {

    public PaymentPolicyPeriodNotFoundException(UUID policyPeriodId) {
        super("Policy period not found: " + policyPeriodId);
    }
}
