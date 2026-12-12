
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.Customer360Response;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.dto.PolicyResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Customer360ServiceTest {

    @Mock
    private CustomerService customerService;

    @Mock
    private PolicyApplicationService policyApplicationService;

    @Mock
    private PolicyService policyService;

    @InjectMocks
    private Customer360Service customer360Service;

    private UUID customerId;

    private CustomerResponse customerResponse;
    private List<PolicyApplicationResponse> applications;
    private List<PolicyResponse> policies;

    @BeforeEach
    void setUp() {

        customerId = UUID.randomUUID();

        customerResponse = mock(CustomerResponse.class);

        PolicyApplicationResponse applicationResponse =
                mock(PolicyApplicationResponse.class);

        PolicyResponse policyResponse =
                mock(PolicyResponse.class);

        applications = List.of(applicationResponse);
        policies = List.of(policyResponse);
    }

    // 1. Successfully retrieve consolidated customer information

    @Test
    void shouldReturnCustomer360ResponseSuccessfully() {

        when(customerService.getCustomerById(customerId))
                .thenReturn(customerResponse);

        when(policyApplicationService
                .getApplicationsByCustomer(customerId))
                .thenReturn(applications);

        when(policyService.getPoliciesByCustomer(customerId))
                .thenReturn(policies);

        Customer360Response response =
                customer360Service.getCustomer360(customerId);

        assertNotNull(response);

        assertSame(customerResponse, response.getCustomer());
        assertSame(applications, response.getApplications());
        assertSame(policies, response.getPolicies());

        verify(customerService).getCustomerById(customerId);

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);

        verify(policyService).getPoliciesByCustomer(customerId);

        verifyNoMoreInteractions(
                customerService,
                policyApplicationService,
                policyService
        );
    }

    // 2. Customer has no applications or policies

    @Test
    void shouldReturnCustomer360ResponseWithEmptyCollections() {

        when(customerService.getCustomerById(customerId))
                .thenReturn(customerResponse);

        when(policyApplicationService
                .getApplicationsByCustomer(customerId))
                .thenReturn(List.of());

        when(policyService.getPoliciesByCustomer(customerId))
                .thenReturn(List.of());

        Customer360Response response =
                customer360Service.getCustomer360(customerId);

        assertNotNull(response);
        assertSame(customerResponse, response.getCustomer());
        assertNotNull(response.getApplications());
        assertNotNull(response.getPolicies());
        assertTrue(response.getApplications().isEmpty());
        assertTrue(response.getPolicies().isEmpty());

        verify(customerService).getCustomerById(customerId);

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);

        verify(policyService).getPoliciesByCustomer(customerId);
    }

    // 3. CustomerService exception is propagated

    @Test
    void shouldPropagateExceptionWhenCustomerRetrievalFails() {

        RuntimeException expectedException =
                new RuntimeException("Customer retrieval failed");

        when(customerService.getCustomerById(customerId))
                .thenThrow(expectedException);

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> customer360Service.getCustomer360(customerId)
        );

        assertSame(expectedException, actualException);

        verify(customerService).getCustomerById(customerId);

        verifyNoInteractions(
                policyApplicationService,
                policyService
        );
    }

    // 4. PolicyApplicationService exception is propagated

    @Test
    void shouldPropagateExceptionWhenApplicationRetrievalFails() {

        RuntimeException expectedException =
                new RuntimeException("Application retrieval failed");

        when(customerService.getCustomerById(customerId))
                .thenReturn(customerResponse);

        when(policyApplicationService
                .getApplicationsByCustomer(customerId))
                .thenThrow(expectedException);

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> customer360Service.getCustomer360(customerId)
        );

        assertSame(expectedException, actualException);

        verify(customerService).getCustomerById(customerId);

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);

        verifyNoInteractions(policyService);
    }

    // 5. PolicyService exception is propagated

    @Test
    void shouldPropagateExceptionWhenPolicyRetrievalFails() {

        RuntimeException expectedException =
                new RuntimeException("Policy retrieval failed");

        when(customerService.getCustomerById(customerId))
                .thenReturn(customerResponse);

        when(policyApplicationService
                .getApplicationsByCustomer(customerId))
                .thenReturn(applications);

        when(policyService.getPoliciesByCustomer(customerId))
                .thenThrow(expectedException);

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> customer360Service.getCustomer360(customerId)
        );

        assertSame(expectedException, actualException);

        verify(customerService).getCustomerById(customerId);

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);

        verify(policyService).getPoliciesByCustomer(customerId);
    }
}