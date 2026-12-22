package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyResponse;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.repository.PolicyPeriodRepository;
import com.company.insurance.policy.repository.PolicyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PolicyService {

    private final PolicyRepository policyRepository;
    private final PolicyPeriodRepository policyPeriodRepository;

    public PolicyService(
            PolicyRepository policyRepository,
            PolicyPeriodRepository policyPeriodRepository) {
        this.policyRepository = policyRepository;
        this.policyPeriodRepository = policyPeriodRepository;
    }

    public List<PolicyResponse> getPoliciesByCustomer(UUID customerId) {

        return policyRepository.findByCustomer_Id(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private PolicyResponse mapToResponse(Policy policy) {

        PolicyPeriod period = getCurrentPolicyPeriod(policy.getId());

        return new PolicyResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getCustomer().getId(),
                policy.getInsuranceProduct().getId(),
                policy.getInsuranceProduct().getProductName(),
                period.getStartDate(),
                period.getEndDate(),
                period.getPremium(),
                period.getStatus(),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }

    private PolicyPeriod getCurrentPolicyPeriod(UUID policyId) {

        return policyPeriodRepository
                .findByPolicyIdAndStatus(policyId, "ACTIVE")
                .or(() -> policyPeriodRepository
                        .findByPolicyIdOrderByTermNumberDesc(policyId)
                        .stream()
                        .findFirst())
                .orElseThrow(() -> new IllegalStateException(
                        "No policy period found for policy ID: " + policyId
                ));
    }
}