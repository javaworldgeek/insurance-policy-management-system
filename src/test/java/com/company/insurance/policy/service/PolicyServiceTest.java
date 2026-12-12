
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyResponse;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.entity.Policy;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @InjectMocks
    private PolicyService policyService;

    private UUID customerId;
    private UUID productId;
    private UUID policyId;

    private Customer customer;
    private InsuranceProduct insuranceProduct;
    private Policy policy;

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
                "POL-2026-001",
                new BigDecimal("15000.00"),
                "ACTIVE",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 11, 30)
        );
    }

    // Helper method to create policy entities

    private Policy buildPolicy(
            UUID id,
            String policyNumber,
            BigDecimal premium,
            String status,
            LocalDate startDate,
            LocalDate endDate) {

        Policy policy = new Policy();

        policy.setId(id);
        policy.setPolicyNumber(policyNumber);
        policy.setCustomer(customer);
        policy.setInsuranceProduct(insuranceProduct);
        policy.setStartDate(startDate);
        policy.setEndDate(endDate);
        policy.setPremium(premium);
        policy.setStatus(status);

        policy.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30)
        );

        policy.setUpdatedAt(
                LocalDateTime.of(2026, 12, 2, 11, 30)
        );

        return policy;
    }

    // 1. Retrieve one policy for a customer

    @Test
    void shouldReturnPolicyForCustomer() {

        when(policyRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of(policy));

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
    }

    // 2. Retrieve multiple policies for a customer

    @Test
    void shouldReturnMultiplePoliciesForCustomer() {

        Policy secondPolicy = buildPolicy(
                UUID.randomUUID(),
                "POL-2026-002",
                new BigDecimal("25000.00"),
                "PENDING",
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 12, 31)
        );

        when(policyRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of(policy, secondPolicy));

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
                "PENDING",
                responses.get(1).getStatus()
        );

        verify(policyRepository, times(1))
                .findByCustomer_Id(customerId);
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
    }
}