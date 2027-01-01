package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.PolicyApplicationRequest;
import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.entity.ApplicationStatusHistory;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.entity.PolicyApplication;
import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.exception.InactiveInsuranceProductException;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.repository.CustomerRepository;
import com.company.insurance.policy.repository.InsuranceProductRepository;
import com.company.insurance.policy.repository.PolicyApplicationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyApplicationServiceTest {

    @Mock
    private PolicyApplicationRepository policyApplicationRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private InsuranceProductRepository insuranceProductRepository;

    @Mock
    private ProductEligibilityService productEligibilityService;

    @InjectMocks
    private PolicyApplicationService policyApplicationService;

    private UUID applicationId;
    private UUID customerId;
    private UUID productId;

    private Customer customer;
    private InsuranceProduct insuranceProduct;
    private PolicyApplication policyApplication;

    @BeforeEach
    void setUp() {

        applicationId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();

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

        insuranceProduct.setMinimumCoverageAmount(
                new BigDecimal("100000.00"));

        insuranceProduct.setMaximumCoverageAmount(
                new BigDecimal("10000000.00"));

        insuranceProduct.setEffectiveFrom(
                LocalDate.of(2026, 1, 1));

        insuranceProduct.setEffectiveTo(null);

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 1, 10, 30);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 12, 2, 11, 30);

        policyApplication = new PolicyApplication();

        policyApplication.setId(applicationId);
        policyApplication.setApplicationNumber("APP-2026-001");
        policyApplication.setCustomer(customer);
        policyApplication.setInsuranceProduct(insuranceProduct);
        policyApplication.setStatus("SUBMITTED");
        policyApplication.setRequestedStartDate(
                LocalDate.of(2027, 1, 1)
        );
        policyApplication.setRequestedEndDate(
                LocalDate.of(2027, 12, 31)
        );
        policyApplication.setCreatedAt(createdAt);
        policyApplication.setUpdatedAt(updatedAt);
    }

    // 1. Get all policy applications

    @Test
    void shouldReturnAllPolicyApplications() {

        when(policyApplicationRepository.findAll())
                .thenReturn(List.of(policyApplication));

        List<PolicyApplicationResponse> responses =
                policyApplicationService.getAllApplications();

        assertNotNull(responses);
        assertEquals(1, responses.size());

        PolicyApplicationResponse response = responses.get(0);

        assertEquals(applicationId, response.getId());
        assertEquals("APP-2026-001", response.getApplicationNumber());
        assertEquals(customerId, response.getCustomerId());
        assertEquals("John Smith", response.getCustomerName());
        assertEquals(productId, response.getProductId());
        assertEquals("Health Insurance", response.getProductName());
        assertEquals("SUBMITTED", response.getStatus());

        assertEquals(
                LocalDate.of(2027, 1, 1),
                response.getRequestedStartDate()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 1, 10, 30),
                response.getCreatedAt()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 2, 11, 30),
                response.getUpdatedAt()
        );

        verify(policyApplicationRepository).findAll();
    }

    // 2. Get all applications when repository is empty

    @Test
    void shouldReturnEmptyListWhenNoApplicationsExist() {

        when(policyApplicationRepository.findAll())
                .thenReturn(List.of());

        List<PolicyApplicationResponse> responses =
                policyApplicationService.getAllApplications();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(policyApplicationRepository).findAll();
    }

    // 3. Get application by ID

    @Test
    void shouldReturnApplicationWhenIdExists() {

        when(policyApplicationRepository.findById(applicationId))
                .thenReturn(Optional.of(policyApplication));

        PolicyApplicationResponse response =
                policyApplicationService.getApplicationById(applicationId);

        assertNotNull(response);
        assertEquals(applicationId, response.getId());
        assertEquals("APP-2026-001", response.getApplicationNumber());
        assertEquals("John Smith", response.getCustomerName());
        assertEquals("Health Insurance", response.getProductName());
        assertEquals("SUBMITTED", response.getStatus());

        verify(policyApplicationRepository).findById(applicationId);
    }

    // 4. Application not found

    @Test
    void shouldThrowExceptionWhenApplicationDoesNotExist() {

        UUID unknownApplicationId = UUID.randomUUID();

        when(policyApplicationRepository.findById(unknownApplicationId))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyApplicationNotFoundException.class,
                () -> policyApplicationService
                        .getApplicationById(unknownApplicationId)
        );

        verify(policyApplicationRepository)
                .findById(unknownApplicationId);
    }

    // 5. Get applications by customer ID

    @Test
    void shouldReturnApplicationsForCustomer() {

        when(policyApplicationRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of(policyApplication));

        List<PolicyApplicationResponse> responses =
                policyApplicationService
                        .getApplicationsByCustomer(customerId);

        assertNotNull(responses);
        assertEquals(1, responses.size());

        assertEquals(customerId, responses.get(0).getCustomerId());
        assertEquals("John Smith", responses.get(0).getCustomerName());

        verify(policyApplicationRepository)
                .findByCustomer_Id(customerId);
    }

    // 6. No applications for customer

    @Test
    void shouldReturnEmptyListWhenCustomerHasNoApplications() {

        when(policyApplicationRepository.findByCustomer_Id(customerId))
                .thenReturn(List.of());

        List<PolicyApplicationResponse> responses =
                policyApplicationService
                        .getApplicationsByCustomer(customerId);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(policyApplicationRepository)
                .findByCustomer_Id(customerId);
    }

    // 7. Get applications by status

    @Test
    void shouldReturnApplicationsByStatus() {

        when(policyApplicationRepository.findByStatusIgnoreCase("SUBMITTED"))
                .thenReturn(List.of(policyApplication));

        List<PolicyApplicationResponse> responses =
                policyApplicationService
                        .getApplicationsByStatus("SUBMITTED");

        assertNotNull(responses);
        assertEquals(1, responses.size());

        assertEquals("SUBMITTED", responses.get(0).getStatus());

        assertEquals(
                "APP-2026-001",
                responses.get(0).getApplicationNumber()
        );

        verify(policyApplicationRepository)
                .findByStatusIgnoreCase("SUBMITTED");
    }

    // 8. No applications for requested status

    @Test
    void shouldReturnEmptyListWhenNoApplicationsMatchStatus() {

        when(policyApplicationRepository.findByStatusIgnoreCase("REJECTED"))
                .thenReturn(List.of());

        List<PolicyApplicationResponse> responses =
                policyApplicationService
                        .getApplicationsByStatus("REJECTED");

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(policyApplicationRepository)
                .findByStatusIgnoreCase("REJECTED");
    }

    // 9. Create application successfully

    @Test
    void shouldCreateApplicationWhenCustomerAndProductAreValid() {

        LocalDate startDate = LocalDate.of(2027, 1, 1);
        LocalDate endDate = LocalDate.of(2027, 12, 31);
        BigDecimal coverageAmount = new BigDecimal("5000000.00");

        PolicyApplicationRequest request =
                new PolicyApplicationRequest(
                        customerId,
                        productId,
                        startDate,
                        endDate,
                        coverageAmount
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(insuranceProductRepository.findById(productId))
                .thenReturn(Optional.of(insuranceProduct));

        when(policyApplicationRepository.getNextApplicationNumberSequence())
                .thenReturn(4L);

        when(policyApplicationRepository.save(any(PolicyApplication.class)))
                .thenAnswer(invocation -> {

                    PolicyApplication saved =
                            invocation.getArgument(0);

                    saved.setId(applicationId);
                    saved.setCreatedAt(LocalDateTime.now());
                    saved.setUpdatedAt(LocalDateTime.now());

                    return saved;
                });

        PolicyApplicationResponse response =
                policyApplicationService.createApplication(request);

        assertNotNull(response);
        assertEquals(applicationId, response.getId());

        assertEquals(
                String.format("APP-%d-000004", Year.now().getValue()),
                response.getApplicationNumber()
        );

        assertEquals(customerId, response.getCustomerId());
        assertEquals(productId, response.getProductId());
        assertEquals("John Smith", response.getCustomerName());
        assertEquals("Health Insurance", response.getProductName());
        assertEquals("SUBMITTED", response.getStatus());

        ArgumentCaptor<PolicyApplication> captor =
                ArgumentCaptor.forClass(PolicyApplication.class);

        verify(policyApplicationRepository).save(captor.capture());

        PolicyApplication savedApplication = captor.getValue();

        assertEquals("SUBMITTED", savedApplication.getStatus());

        assertEquals(
                coverageAmount,
                savedApplication.getRequestedCoverageAmount()
        );

        assertEquals(
                startDate,
                savedApplication.getRequestedStartDate()
        );

        assertEquals(
                endDate,
                savedApplication.getRequestedEndDate()
        );

        assertEquals(1, savedApplication.getStatusHistory().size());

        ApplicationStatusHistory history =
                savedApplication.getStatusHistory().get(0);

        assertNull(history.getPreviousStatus());
        assertEquals("SUBMITTED", history.getNewStatus());
        assertEquals("SYSTEM", history.getChangedBy());
        assertEquals("Application submitted", history.getRemarks());

        verify(customerRepository).findById(customerId);
        verify(insuranceProductRepository).findById(productId);

        verify(productEligibilityService).validateEligibility(
                insuranceProduct,
                startDate,
                endDate,
                coverageAmount
        );

        verify(policyApplicationRepository)
                .getNextApplicationNumberSequence();
    }

    // 10. Customer does not exist

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExistDuringCreation() {

        PolicyApplicationRequest request =
                new PolicyApplicationRequest(
                        customerId,
                        productId,
                        LocalDate.of(2027, 1, 1),
                        LocalDate.of(2027, 12, 31),
                        new BigDecimal("5000000.00")
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> policyApplicationService.createApplication(request)
        );

        verify(customerRepository).findById(customerId);
        verifyNoInteractions(insuranceProductRepository);
        verify(policyApplicationRepository, never()).save(any());

        verify(policyApplicationRepository, never())
                .getNextApplicationNumberSequence();

        verifyNoInteractions(productEligibilityService);
    }

    // 11. Product does not exist

    @Test
    void shouldThrowExceptionWhenProductDoesNotExistDuringCreation() {

        PolicyApplicationRequest request =
                new PolicyApplicationRequest(
                        customerId,
                        productId,
                        LocalDate.of(2027, 1, 1),
                        LocalDate.of(2027, 12, 31),
                        new BigDecimal("5000000.00")
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(insuranceProductRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                InsuranceProductNotFoundException.class,
                () -> policyApplicationService.createApplication(request)
        );

        verify(customerRepository).findById(customerId);
        verify(insuranceProductRepository).findById(productId);
        verify(policyApplicationRepository, never()).save(any());

        verify(policyApplicationRepository, never())
                .getNextApplicationNumberSequence();

        verifyNoInteractions(productEligibilityService);
    }

    // 12. Product is inactive

    @Test
    void shouldThrowExceptionWhenProductIsInactiveDuringCreation() {

        insuranceProduct.setActive(false);

        PolicyApplicationRequest request =
                new PolicyApplicationRequest(
                        customerId,
                        productId,
                        LocalDate.of(2027, 1, 1),
                        LocalDate.of(2027, 12, 31),
                        new BigDecimal("5000000.00")
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(insuranceProductRepository.findById(productId))
                .thenReturn(Optional.of(insuranceProduct));

        assertThrows(
                InactiveInsuranceProductException.class,
                () -> policyApplicationService.createApplication(request)
        );

        verify(customerRepository).findById(customerId);
        verify(insuranceProductRepository).findById(productId);
        verify(policyApplicationRepository, never()).save(any());

        verify(policyApplicationRepository, never())
                .getNextApplicationNumberSequence();

        verifyNoInteractions(productEligibilityService);
    }
}