package com.company.insurance.policy.service.risk;

public interface RiskValidator<T> {

    String getSupportedProductCode();

    RiskValidationResult validate(T request);
}