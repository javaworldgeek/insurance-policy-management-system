
package com.company.insurance.policy.dto;

import java.util.List;

public class Customer360Response {

    private CustomerResponse customer;

    private List<PolicyApplicationResponse> applications;

    private List<PolicyResponse> policies;

    public Customer360Response() {
    }

    public Customer360Response(
            CustomerResponse customer,
            List<PolicyApplicationResponse> applications,
            List<PolicyResponse> policies) {

        this.customer = customer;
        this.applications = applications;
        this.policies = policies;
    }

    public CustomerResponse getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerResponse customer) {
        this.customer = customer;
    }

    public List<PolicyApplicationResponse> getApplications() {
        return applications;
    }

    public void setApplications(
            List<PolicyApplicationResponse> applications) {
        this.applications = applications;
    }

    public List<PolicyResponse> getPolicies() {
        return policies;
    }

    public void setPolicies(List<PolicyResponse> policies) {
        this.policies = policies;
    }
}