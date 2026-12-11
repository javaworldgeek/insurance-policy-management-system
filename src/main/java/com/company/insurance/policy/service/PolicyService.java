
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyResponse;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.repository.PolicyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PolicyService {

    private final PolicyRepository policyRepository;

    // Constructor injection
    public PolicyService(PolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    // Get all policies belonging to a customer
    public List<PolicyResponse> getPoliciesByCustomer(UUID customerId) {

        return policyRepository.findByCustomer_Id(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Convert Policy Entity to PolicyResponse DTO
    private PolicyResponse mapToResponse(Policy policy) {

        return new PolicyResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getCustomer().getId(),
                policy.getInsuranceProduct().getId(),
                policy.getInsuranceProduct().getProductName(),
                policy.getStartDate(),
                policy.getEndDate(),
                policy.getPremium(),
                policy.getStatus(),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }
}