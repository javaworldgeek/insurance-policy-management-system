package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.HealthRiskRequest;
import com.company.insurance.policy.dto.HomeRiskRequest;
import com.company.insurance.policy.dto.MotorRiskRequest;
import com.company.insurance.policy.dto.RiskAssessmentResponse;
import com.company.insurance.policy.entity.*;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.repository.*;
import com.company.insurance.policy.service.risk.*;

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
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RiskValidationServiceTest {

    @Mock
    private PolicyApplicationRepository applicationRepository;

    @Mock
    private RiskAssessmentRepository riskAssessmentRepository;

    @Mock
    private MotorRiskDetailsRepository motorRiskDetailsRepository;

    @Mock
    private HealthRiskDetailsRepository healthRiskDetailsRepository;

    @Mock
    private HomeRiskDetailsRepository homeRiskDetailsRepository;

    @Mock
    private MotorRiskValidator motorRiskValidator;

    @Mock
    private HealthRiskValidator healthRiskValidator;

    @Mock
    private HomeRiskValidator homeRiskValidator;

    @InjectMocks
    private RiskValidationService riskValidationService;

    private UUID applicationId;
    private PolicyApplication application;
    private InsuranceProduct insuranceProduct;

    @BeforeEach
    void setUp() {

        applicationId = UUID.randomUUID();

        insuranceProduct = new InsuranceProduct();

        application = new PolicyApplication();
        application.setId(applicationId);
        application.setInsuranceProduct(insuranceProduct);
        application.setRiskAssessments(new ArrayList<>());

        lenient().when(applicationRepository.findById(applicationId))
                .thenReturn(Optional.of(application));

        lenient().when(riskAssessmentRepository.save(any(RiskAssessment.class)))
                .thenAnswer(invocation -> {

                    RiskAssessment assessment =
                            invocation.getArgument(0);

                    assessment.setId(UUID.randomUUID());
                    assessment.setAssessedAt(LocalDateTime.now());

                    return assessment;
                });

        lenient().when(riskAssessmentRepository
                .findTopByApplication_IdOrderByAssessmentNumberDesc(
                        applicationId))
                .thenReturn(Optional.empty());
    }

    // 1. Motor risk assessment

    @Test
    void shouldAssessMotorRiskSuccessfully() {

        insuranceProduct.setProductCode("MOTOR-COMP");

        MotorRiskRequest request = createMotorRequest();

        RiskValidationResult validationResult =
                new RiskValidationResult(
                        "ACCEPTED",
                        new BigDecimal("20.00"),
                        "Standard motor risk accepted"
                );

        when(motorRiskValidator.validate(request))
                .thenReturn(validationResult);

        RiskAssessmentResponse response =
                riskValidationService.assessMotorRisk(
                        applicationId,
                        request
                );

        assertNotNull(response);
        assertNotNull(response.getRiskAssessmentId());
        assertEquals(applicationId, response.getApplicationId());
        assertEquals(1, response.getAssessmentNumber());
        assertEquals("ACCEPTED", response.getOutcome());
        assertEquals(new BigDecimal("20.00"), response.getRiskScore());

        ArgumentCaptor<RiskAssessment> assessmentCaptor =
                ArgumentCaptor.forClass(RiskAssessment.class);

        verify(riskAssessmentRepository)
                .save(assessmentCaptor.capture());

        RiskAssessment savedAssessment = assessmentCaptor.getValue();

        assertEquals("ACCEPTED", savedAssessment.getOutcome());
        assertEquals("SYSTEM", savedAssessment.getAssessedBy());

        ArgumentCaptor<MotorRiskDetails> detailsCaptor =
                ArgumentCaptor.forClass(MotorRiskDetails.class);

        verify(motorRiskDetailsRepository)
                .save(detailsCaptor.capture());

        MotorRiskDetails savedDetails = detailsCaptor.getValue();

        assertEquals("TN38AB1234",
                savedDetails.getVehicleRegistrationNumber());

        assertEquals("Tata", savedDetails.getVehicleMake());
        assertEquals("Nexon", savedDetails.getVehicleModel());
        assertEquals(2024, savedDetails.getManufacturingYear());
        assertEquals("PRIVATE", savedDetails.getVehicleUsage());
        assertEquals(0, savedDetails.getPreviousClaimsCount());

        assertEquals(savedAssessment, savedDetails.getRiskAssessment());

        verify(motorRiskValidator).validate(request);
        verifyNoInteractions(
                healthRiskValidator,
                homeRiskValidator,
                healthRiskDetailsRepository,
                homeRiskDetailsRepository
        );
    }

    // 2. Health risk assessment with multiple members

    @Test
    void shouldAssessHealthRiskAndSaveAllMembers() {

        insuranceProduct.setProductCode("HEALTH-FAM");

        HealthRiskRequest request = createHealthRequest();

        RiskValidationResult validationResult =
                new RiskValidationResult(
                        "REFERRED",
                        new BigDecimal("65.00"),
                        "Pre-existing medical conditions require review"
                );

        when(healthRiskValidator.validate(request))
                .thenReturn(validationResult);

        RiskAssessmentResponse response =
                riskValidationService.assessHealthRisk(
                        applicationId,
                        request
                );

        assertNotNull(response);
        assertEquals("REFERRED", response.getOutcome());
        assertEquals(1, response.getAssessmentNumber());

        ArgumentCaptor<HealthRiskDetails> detailsCaptor =
                ArgumentCaptor.forClass(HealthRiskDetails.class);

        verify(healthRiskDetailsRepository)
                .save(detailsCaptor.capture());

        HealthRiskDetails savedDetails = detailsCaptor.getValue();

        assertEquals(2, savedDetails.getNumberOfMembers());
        assertEquals(Boolean.TRUE,
                savedDetails.getFamilyMedicalDeclaration());

        assertEquals(1, savedDetails.getPreviousFamilyClaimsCount());

        assertEquals(2, savedDetails.getMembers().size());

        HealthRiskMember firstMember =
                savedDetails.getMembers().get(0);

        assertEquals("John", firstMember.getMemberName());
        assertEquals("SELF", firstMember.getRelationship());
        assertEquals(savedDetails, firstMember.getHealthRiskDetails());

        HealthRiskMember secondMember =
                savedDetails.getMembers().get(1);

        assertEquals("Jane", secondMember.getMemberName());
        assertEquals("SPOUSE", secondMember.getRelationship());
        assertEquals(savedDetails, secondMember.getHealthRiskDetails());

        assertEquals(
                response.getRiskAssessmentId(),
                savedDetails.getRiskAssessment().getId()
        );

        verify(healthRiskValidator).validate(request);

        verifyNoInteractions(
                motorRiskValidator,
                homeRiskValidator,
                motorRiskDetailsRepository,
                homeRiskDetailsRepository
        );
    }

    // 3. Home risk assessment

    @Test
    void shouldAssessHomeRiskSuccessfully() {

        insuranceProduct.setProductCode("HOME-PROT");

        HomeRiskRequest request = createHomeRequest();

        RiskValidationResult validationResult =
                new RiskValidationResult(
                        "ACCEPTED",
                        new BigDecimal("20.00"),
                        "Standard residential property accepted"
                );

        when(homeRiskValidator.validate(request))
                .thenReturn(validationResult);

        RiskAssessmentResponse response =
                riskValidationService.assessHomeRisk(
                        applicationId,
                        request
                );

        assertNotNull(response);
        assertEquals("ACCEPTED", response.getOutcome());

        ArgumentCaptor<HomeRiskDetails> detailsCaptor =
                ArgumentCaptor.forClass(HomeRiskDetails.class);

        verify(homeRiskDetailsRepository)
                .save(detailsCaptor.capture());

        HomeRiskDetails savedDetails = detailsCaptor.getValue();

        assertEquals("APARTMENT", savedDetails.getPropertyType());
        assertEquals("RESIDENTIAL", savedDetails.getPropertyUsage());
        assertEquals(2020, savedDetails.getConstructionYear());

        assertEquals(
                new BigDecimal("7500000.00"),
                savedDetails.getPropertyValue()
        );

        assertEquals("Coimbatore", savedDetails.getPropertyLocation());
        assertEquals(0, savedDetails.getPreviousClaimsCount());

        assertEquals(
                response.getRiskAssessmentId(),
                savedDetails.getRiskAssessment().getId()
        );

        verify(homeRiskValidator).validate(request);

        verifyNoInteractions(
                motorRiskValidator,
                healthRiskValidator,
                motorRiskDetailsRepository,
                healthRiskDetailsRepository
        );
    }

    // 4. Increment assessment number

    @Test
    void shouldIncrementAssessmentNumberForRepeatedAssessment() {

        insuranceProduct.setProductCode("MOTOR-COMP");

        MotorRiskRequest request = createMotorRequest();

        RiskValidationResult result =
                new RiskValidationResult(
                        "REFERRED",
                        new BigDecimal("65.00"),
                        "Older vehicle requires review"
                );

        when(motorRiskValidator.validate(request))
                .thenReturn(result);

        RiskAssessment previousAssessment = new RiskAssessment();
        previousAssessment.setAssessmentNumber(2);

        when(riskAssessmentRepository
                .findTopByApplication_IdOrderByAssessmentNumberDesc(
                        applicationId))
                .thenReturn(Optional.of(previousAssessment));

        RiskAssessmentResponse response =
                riskValidationService.assessMotorRisk(
                        applicationId,
                        request
                );

        assertEquals(3, response.getAssessmentNumber());

        ArgumentCaptor<RiskAssessment> captor =
                ArgumentCaptor.forClass(RiskAssessment.class);

        verify(riskAssessmentRepository).save(captor.capture());

        assertEquals(3, captor.getValue().getAssessmentNumber());
    }

    // 5. Application does not exist

    @Test
    void shouldThrowExceptionWhenApplicationDoesNotExist() {

        UUID unknownApplicationId = UUID.randomUUID();

        when(applicationRepository.findById(unknownApplicationId))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyApplicationNotFoundException.class,
                () -> riskValidationService.assessMotorRisk(
                        unknownApplicationId,
                        createMotorRequest()
                )
        );

        verify(riskAssessmentRepository, never())
                .save(any(RiskAssessment.class));

        verifyNoInteractions(
                motorRiskValidator,
                healthRiskValidator,
                homeRiskValidator,
                motorRiskDetailsRepository,
                healthRiskDetailsRepository,
                homeRiskDetailsRepository
        );
    }

    // 6. Product mismatch

    @Test
    void shouldRejectMotorAssessmentForHealthProduct() {

        insuranceProduct.setProductCode("HEALTH-FAM");

        assertThrows(
                IllegalArgumentException.class,
                () -> riskValidationService.assessMotorRisk(
                        applicationId,
                        createMotorRequest()
                )
        );

        verifyNoInteractions(
                motorRiskValidator,
                riskAssessmentRepository,
                motorRiskDetailsRepository
        );
    }

    @Test
    void shouldRejectHealthAssessmentForMotorProduct() {

        insuranceProduct.setProductCode("MOTOR-COMP");

        assertThrows(
                IllegalArgumentException.class,
                () -> riskValidationService.assessHealthRisk(
                        applicationId,
                        createHealthRequest()
                )
        );

        verifyNoInteractions(
                healthRiskValidator,
                riskAssessmentRepository,
                healthRiskDetailsRepository
        );
    }

    @Test
    void shouldRejectHomeAssessmentForMotorProduct() {

        insuranceProduct.setProductCode("MOTOR-COMP");

        assertThrows(
                IllegalArgumentException.class,
                () -> riskValidationService.assessHomeRisk(
                        applicationId,
                        createHomeRequest()
                )
        );

        verifyNoInteractions(
                homeRiskValidator,
                riskAssessmentRepository,
                homeRiskDetailsRepository
        );
    }

    // Test data builders

    private MotorRiskRequest createMotorRequest() {

        MotorRiskRequest request = new MotorRiskRequest();

        request.setVehicleRegistrationNumber("TN38AB1234");
        request.setVehicleMake("Tata");
        request.setVehicleModel("Nexon");
        request.setManufacturingYear(2024);
        request.setVehicleValue(new BigDecimal("1200000.00"));
        request.setVehicleUsage("PRIVATE");
        request.setPreviousClaimsCount(0);

        return request;
    }

    private HealthRiskRequest createHealthRequest() {

        HealthRiskRequest request = new HealthRiskRequest();

        request.setFamilyMedicalDeclaration(true);
        request.setPreviousFamilyClaimsCount(1);

        HealthRiskRequest.HealthRiskMemberRequest firstMember =
                new HealthRiskRequest.HealthRiskMemberRequest();

        firstMember.setMemberName("John");
        firstMember.setRelationship("SELF");
        firstMember.setDateOfBirth(LocalDate.of(1990, 5, 10));
        firstMember.setPreExistingConditions(true);
        firstMember.setPreviousClaimsCount(0);

        HealthRiskRequest.HealthRiskMemberRequest secondMember =
                new HealthRiskRequest.HealthRiskMemberRequest();

        secondMember.setMemberName("Jane");
        secondMember.setRelationship("SPOUSE");
        secondMember.setDateOfBirth(LocalDate.of(1992, 8, 15));
        secondMember.setPreExistingConditions(false);
        secondMember.setPreviousClaimsCount(0);

        request.getMembers().add(firstMember);
        request.getMembers().add(secondMember);

        return request;
    }

    private HomeRiskRequest createHomeRequest() {

        HomeRiskRequest request = new HomeRiskRequest();

        request.setPropertyType("APARTMENT");
        request.setPropertyUsage("RESIDENTIAL");
        request.setConstructionYear(2020);
        request.setPropertyValue(new BigDecimal("7500000.00"));
        request.setPropertyLocation("Coimbatore");
        request.setPreviousClaimsCount(0);

        return request;
    }
}