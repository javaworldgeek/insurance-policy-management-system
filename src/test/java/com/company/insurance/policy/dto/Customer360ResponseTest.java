
package com.company.insurance.policy.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Customer360ResponseTest {

    // 1. Verify default constructor
    @Test
    void shouldCreateCustomer360ResponseUsingDefaultConstructor() {

        Customer360Response response = new Customer360Response();

        assertNotNull(response);
        assertNull(response.getCustomer());
        assertNull(response.getApplications());
        assertNull(response.getPolicies());
    }

    // 2. Verify parameterized constructor
    @Test
    void shouldCreateCustomer360ResponseUsingParameterizedConstructor() {

        CustomerResponse customer = new CustomerResponse();

        List<PolicyApplicationResponse> applications = List.of();
        List<PolicyResponse> policies = List.of();

        Customer360Response response =
                new Customer360Response(
                        customer,
                        applications,
                        policies
                );

        assertSame(customer, response.getCustomer());
        assertSame(applications, response.getApplications());
        assertSame(policies, response.getPolicies());
    }

    // 3. Verify all setters and getters
    @Test
    void shouldSetAndGetAllCustomer360ResponseFields() {

        CustomerResponse customer = new CustomerResponse();

        List<PolicyApplicationResponse> applications = List.of();
        List<PolicyResponse> policies = List.of();

        Customer360Response response = new Customer360Response();

        response.setCustomer(customer);
        response.setApplications(applications);
        response.setPolicies(policies);

        assertSame(customer, response.getCustomer());
        assertSame(applications, response.getApplications());
        assertSame(policies, response.getPolicies());
    }
}