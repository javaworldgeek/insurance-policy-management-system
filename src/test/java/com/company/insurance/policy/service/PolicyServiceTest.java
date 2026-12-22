package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyResponse;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.repository.PolicyPeriodRepository;
import com.company.insurance.policy.repository.PolicyRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private PolicyPeriodRepository policyPeriodRepository;

    @InjectMocks
    private PolicyService policyService;

    private UUID customerId;
    private UUID productId;
    private UUID policyId;

    private Customer customer;
    private InsuranceProduct insuranceProduct;
    private Policy policy;
    private PolicyPeriod policyPeriod;

    @BeforeEach
    void setUp() {

        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();
        policyId = UUID.randomUUID();

        customer = new Customer(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );

        customer.setId(customerId);

        insuranceProduct = new InsuranceProduct();
        insuranceProduct.setId(productId);
        insuranceProduct.setProductCode("HLT001");
        insuranceProduct.setProductName("Health Insurance");
        insuranceProduct.setActive(true);

        policy = buildPolicy(
                policyId,
                "POL-2026-001"
        );

        policyPeriod = buildPolicyPeriod(
                policyId,
                new BigDecimal("15000.00"),
                "ACTIVE",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 11, 30)
        );
    }

    private Policy buildPolicy(
            UUID id,
            String policyNumber) {

        Policy policy = new Policy();

        policy.setId(id);
        policy.setPolicyNumber(policyNumber);
        policy.setCustomer(customer);
        policy.setInsuranceProduct(insuranceProduct);

        policy.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30)
        );

        policy.setUpdatedAt(
                LocalDateTime.of(2026, 12, 2, 11, 30)
        );

        return policy;
    }

    private PolicyPeriod buildPolicyPeriod(
            UUID policyId,
            BigDecimal premium,
            String status,
            LocalDate startDate,
            LocalDate endDate) {

        PolicyPeriod period = new PolicyPeriod();

        period.setId(UUID.randomUUID());
        period.setPolicy(policy);
        period.setTermNumber(1);
        period.setPremium(premium);
        period.setStatus(status);
        period.setStartDate(startDate);
        period.setEndDate(endDate);
        period.setIssuedAt(
                LocalDateTime.of(2026, 12, 1, 10, 0)
        );

        return period;
    }

    // 1. Retrieve one policy for a customer

    @Test
    void shouldReturnPolicyForCustomer() {

        when(policyRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatus(
                policyId, "ACTIVE"))
                .thenReturn(Optional.of(policyPeriod));

        List<PolicyResponse> responses =
                policyService.getPoliciesByCustomer(customerId);

        assertNotNull(responses);
        assertEquals(1, responses.size());

        PolicyResponse response = responses.get(0);

        assertEquals(policyId, response.getId());
        assertEquals("POL-2026-001", response.getPolicyNumber());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(productId, response.getProductId());
        assertEquals("Health Insurance", response.getProductName());

        assertEquals(
                LocalDate.of(2026, 12, 1),
                response.getStartDate()
        );

        assertEquals(
                LocalDate.of(2027, 11, 30),
                response.getEndDate()
        );

        assertEquals(
                new BigDecimal("15000.00"),
                response.getPremium()
        );

        assertEquals("ACTIVE", response.getStatus());

        assertEquals(
                LocalDateTime.of(2026, 12, 1, 10, 30),
                response.getCreatedAt()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 2, 11, 30),
                response.getUpdatedAt()
        );

        verify(policyRepository)
                .findByCustomer_Id(customerId);

        verify(policyPeriodRepository)
                .findByPolicyIdAndStatus(policyId, "ACTIVE");
    }

    // 2. Retrieve multiple policies for a customer

    @Test
    void shouldReturnMultiplePoliciesForCustomer() {

        UUID secondPolicyId = UUID.randomUUID();

        Policy secondPolicy = buildPolicy(
                secondPolicyId,
                "POL-2026-002"
        );

        PolicyPeriod secondPeriod = buildPolicyPeriod(
                secondPolicyId,
                new BigDecimal("25000.00"),
                "ACTIVE",
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 12, 31)
        );

        when(policyRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of(policy, secondPolicy));

        when(policyPeriodRepository.findByPolicyIdAndStatus(
                policyId, "ACTIVE"))
                .thenReturn(Optional.of(policyPeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(
                secondPolicyId, "ACTIVE"))
                .thenReturn(Optional.of(secondPeriod));

        List<PolicyResponse> responses =
                policyService.getPoliciesByCustomer(customerId);

        assertNotNull(responses);
        assertEquals(2, responses.size());

        assertEquals(
                "POL-2026-001",
                responses.get(0).getPolicyNumber()
        );

        assertEquals(
                "POL-2026-002",
                responses.get(1).getPolicyNumber()
        );

        assertEquals(
                new BigDecimal("25000.00"),
                responses.get(1).getPremium()
        );

        assertEquals(
                "ACTIVE",
                responses.get(1).getStatus()
        );

        verify(policyRepository, times(1))
                .findByCustomer_Id(customerId);

        verify(policyPeriodRepository, times(2))
                .findByPolicyIdAndStatus(any(UUID.class), eq("ACTIVE"));
    }

    // 3. Customer has no policies

    @Test
    void shouldReturnEmptyListWhenCustomerHasNoPolicies() {

        when(policyRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of());

        List<PolicyResponse> responses =
                policyService.getPoliciesByCustomer(customerId);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(policyRepository)
                .findByCustomer_Id(customerId);

        verifyNoInteractions(policyPeriodRepository);
    }

    // 4. Verify repository receives the correct customer ID

    @Test
    void shouldPassCorrectCustomerIdToRepository() {

        UUID requestedCustomerId = UUID.randomUUID();

        when(policyRepository.findByCustomer_Id(requestedCustomerId))
                .thenReturn(List.of());

        policyService.getPoliciesByCustomer(requestedCustomerId);

        verify(policyRepository)
                .findByCustomer_Id(requestedCustomerId);

        verifyNoMoreInteractions(policyRepository);
        verifyNoInteractions(policyPeriodRepository);
    }
}