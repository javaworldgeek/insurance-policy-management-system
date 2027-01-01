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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PolicyApplicationService {

    private final PolicyApplicationRepository policyApplicationRepository;
    private final CustomerRepository customerRepository;
    private final InsuranceProductRepository insuranceProductRepository;
    private final ProductEligibilityService productEligibilityService;

    // Constructor Injection
    public PolicyApplicationService(
            PolicyApplicationRepository policyApplicationRepository,
            CustomerRepository customerRepository,
            InsuranceProductRepository insuranceProductRepository,
            ProductEligibilityService productEligibilityService) {

        this.policyApplicationRepository = policyApplicationRepository;
        this.customerRepository = customerRepository;
        this.insuranceProductRepository = insuranceProductRepository;
        this.productEligibilityService = productEligibilityService;
    }

    // Create a new policy application
    @Transactional
    public PolicyApplicationResponse createApplication(
            PolicyApplicationRequest request) {

        // 1. Find customer
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() ->
                        new CustomerNotFoundException(request.getCustomerId()));

        // 2. Find insurance product
        InsuranceProduct product =
                insuranceProductRepository.findById(request.getProductId())
                        .orElseThrow(() ->
                                new InsuranceProductNotFoundException(
                                        request.getProductId()));

        // 3. Validate product availability
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new InactiveInsuranceProductException(product.getId());
        }

        // 4. Validate product eligibility
        productEligibilityService.validateEligibility(
                product,
                request.getRequestedStartDate(),
                request.getRequestedEndDate(),
                request.getRequestedCoverageAmount()
        );

        // 5. Generate application number using database sequence
        LocalDateTime submittedAt = LocalDateTime.now();

        Long sequence =
                policyApplicationRepository.getNextApplicationNumberSequence();

        String applicationNumber = String.format(
                Locale.ROOT,
                "APP-%d-%06d",
                submittedAt.getYear(),
                sequence
        );

        // 6. Create application
        PolicyApplication application = new PolicyApplication();

        application.setApplicationNumber(applicationNumber);
        application.setCustomer(customer);
        application.setInsuranceProduct(product);
        application.setStatus("SUBMITTED");
        application.setRequestedStartDate(request.getRequestedStartDate());
        application.setRequestedEndDate(request.getRequestedEndDate());
        application.setRequestedCoverageAmount(
                request.getRequestedCoverageAmount());
        application.setSubmittedAt(submittedAt);

        // 7. Create initial status history
        ApplicationStatusHistory history = new ApplicationStatusHistory();

        history.setApplication(application);
        history.setPreviousStatus(null);
        history.setNewStatus("SUBMITTED");
        history.setChangedBy("SYSTEM");
        history.setRemarks("Application submitted");

        // Maintain the bidirectional entity relationship
        application.getStatusHistory().add(history);

        // 8. Persist application and history in one transaction
        PolicyApplication savedApplication =
                policyApplicationRepository.save(application);

        // 9. Return response
        return mapToResponse(savedApplication);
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