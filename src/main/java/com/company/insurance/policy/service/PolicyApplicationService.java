
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.entity.PolicyApplication;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.repository.PolicyApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PolicyApplicationService {

    private final PolicyApplicationRepository
            policyApplicationRepository;

    // Constructor Injection
    public PolicyApplicationService(
            PolicyApplicationRepository policyApplicationRepository) {

        this.policyApplicationRepository =
                policyApplicationRepository;
    }

    // Get all policy applications
    public List<PolicyApplicationResponse> getAllApplications() {

        return policyApplicationRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // Get application by ID
    public PolicyApplicationResponse getApplicationById(UUID id) {

        PolicyApplication application =
                policyApplicationRepository.findById(id)
                        .orElseThrow(() ->
                                new PolicyApplicationNotFoundException(id));

        return mapToResponse(application);
    }

    // Get applications by customer ID
    public List<PolicyApplicationResponse> getApplicationsByCustomer(
            UUID customerId) {

        return policyApplicationRepository
                .findByCustomer_Id(customerId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // Get applications by status
    public List<PolicyApplicationResponse> getApplicationsByStatus(
            String status) {

        return policyApplicationRepository
                .findByStatusIgnoreCase(status)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // Entity to DTO mapping
    private PolicyApplicationResponse mapToResponse(
            PolicyApplication application) {

        return new PolicyApplicationResponse(
                application.getId(),
                application.getApplicationNumber(),
                application.getCustomer().getId(),
                application.getCustomer().getFirstName() + " "
                        + application.getCustomer().getLastName(),
                application.getInsuranceProduct().getId(),
                application.getInsuranceProduct().getProductName(),
                application.getStatus(),
                application.getRequestedStartDate(),
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }
}