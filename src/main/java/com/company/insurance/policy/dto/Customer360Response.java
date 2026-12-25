package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Consolidated customer view containing customer details, policy applications and issued policies.")
public class Customer360Response {

    @Schema(description = "Core customer profile.")
    private CustomerResponse customer;

    @Schema(description = "Policy applications submitted by the customer.")
    private List<PolicyApplicationResponse> applications;

    @Schema(description = "Policies issued to the customer.")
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

    public CustomerResponse getCustomer() { return customer; }
    public void setCustomer(CustomerResponse customer) { this.customer = customer; }

    public List<PolicyApplicationResponse> getApplications() { return applications; }
    public void setApplications(List<PolicyApplicationResponse> applications) { this.applications = applications; }

    public List<PolicyResponse> getPolicies() { return policies; }
    public void setPolicies(List<PolicyResponse> policies) { this.policies = policies; }
}