
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.Customer360Response;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.dto.PolicyResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class Customer360Service {

    private final CustomerService customerService;
    private final PolicyApplicationService policyApplicationService;
    private final PolicyService policyService;

    // Constructor injection
    public Customer360Service(
            CustomerService customerService,
            PolicyApplicationService policyApplicationService,
            PolicyService policyService) {

        this.customerService = customerService;
        this.policyApplicationService = policyApplicationService;
        this.policyService = policyService;
    }

    // Retrieve consolidated customer information
    public Customer360Response getCustomer360(UUID customerId) {

        // 1. Retrieve customer details
        CustomerResponse customer =
                customerService.getCustomerById(customerId);

        // 2. Retrieve customer's applications
        List<PolicyApplicationResponse> applications =
                policyApplicationService
                        .getApplicationsByCustomer(customerId);

        // 3. Retrieve customer's issued policies
        List<PolicyResponse> policies =
                policyService.getPoliciesByCustomer(customerId);

        // 4. Combine everything into one response
        return new Customer360Response(
                customer,
                applications,
                policies
        );
    }
}