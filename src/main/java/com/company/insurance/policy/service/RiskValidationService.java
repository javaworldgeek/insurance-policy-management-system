package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.HealthRiskRequest;
import com.company.insurance.policy.dto.HomeRiskRequest;
import com.company.insurance.policy.dto.MotorRiskRequest;
import com.company.insurance.policy.dto.RiskAssessmentResponse;
import com.company.insurance.policy.entity.*;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.repository.*;
import com.company.insurance.policy.service.risk.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RiskValidationService {

    private static final String MOTOR_PRODUCT_CODE = "MOTOR-COMP";
    private static final String HEALTH_PRODUCT_CODE = "HEALTH-FAM";
    private static final String HOME_PRODUCT_CODE = "HOME-PROT";

    private final PolicyApplicationRepository applicationRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;

    private final MotorRiskDetailsRepository motorRiskDetailsRepository;
    private final HealthRiskDetailsRepository healthRiskDetailsRepository;
    private final HomeRiskDetailsRepository homeRiskDetailsRepository;

    private final MotorRiskValidator motorRiskValidator;
    private final HealthRiskValidator healthRiskValidator;
    private final HomeRiskValidator homeRiskValidator;

    public RiskValidationService(
            PolicyApplicationRepository applicationRepository,
            RiskAssessmentRepository riskAssessmentRepository,
            MotorRiskDetailsRepository motorRiskDetailsRepository,
            HealthRiskDetailsRepository healthRiskDetailsRepository,
            HomeRiskDetailsRepository homeRiskDetailsRepository,
            MotorRiskValidator motorRiskValidator,
            HealthRiskValidator healthRiskValidator,
            HomeRiskValidator homeRiskValidator) {

        this.applicationRepository = applicationRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.motorRiskDetailsRepository = motorRiskDetailsRepository;
        this.healthRiskDetailsRepository = healthRiskDetailsRepository;
        this.homeRiskDetailsRepository = homeRiskDetailsRepository;
        this.motorRiskValidator = motorRiskValidator;
        this.healthRiskValidator = healthRiskValidator;
        this.homeRiskValidator = homeRiskValidator;
    }

    @Transactional
    public RiskAssessmentResponse assessMotorRisk(
            UUID applicationId,
            MotorRiskRequest request) {

        PolicyApplication application = getApplication(applicationId);

        validateProduct(application, MOTOR_PRODUCT_CODE);

        RiskValidationResult result =
                motorRiskValidator.validate(request);

        RiskAssessment assessment =
                createAssessment(application, result);

        MotorRiskDetails details = new MotorRiskDetails();

        details.setRiskAssessment(assessment);
        details.setVehicleRegistrationNumber(
                request.getVehicleRegistrationNumber()
        );
        details.setVehicleMake(request.getVehicleMake());
        details.setVehicleModel(request.getVehicleModel());
        details.setManufacturingYear(request.getManufacturingYear());
        details.setVehicleValue(request.getVehicleValue());
        details.setVehicleUsage(request.getVehicleUsage());
        details.setPreviousClaimsCount(request.getPreviousClaimsCount());

        motorRiskDetailsRepository.save(details);

        return toResponse(assessment);
    }

    @Transactional
    public RiskAssessmentResponse assessHealthRisk(
            UUID applicationId,
            HealthRiskRequest request) {

        PolicyApplication application = getApplication(applicationId);

        validateProduct(application, HEALTH_PRODUCT_CODE);

        RiskValidationResult result =
                healthRiskValidator.validate(request);

        RiskAssessment assessment =
                createAssessment(application, result);

        HealthRiskDetails details = new HealthRiskDetails();

        details.setRiskAssessment(assessment);
        details.setNumberOfMembers(request.getMembers().size());
        details.setFamilyMedicalDeclaration(
                request.getFamilyMedicalDeclaration()
        );
        details.setPreviousFamilyClaimsCount(
                request.getPreviousFamilyClaimsCount()
        );

        for (HealthRiskRequest.HealthRiskMemberRequest memberRequest
                : request.getMembers()) {

            HealthRiskMember member = new HealthRiskMember();

            member.setMemberName(memberRequest.getMemberName());
            member.setRelationship(memberRequest.getRelationship());
            member.setDateOfBirth(memberRequest.getDateOfBirth());
            member.setPreExistingConditions(
                    memberRequest.getPreExistingConditions()
            );
            member.setPreviousClaimsCount(
                    memberRequest.getPreviousClaimsCount()
            );

            details.addMember(member);
        }

        healthRiskDetailsRepository.save(details);

        return toResponse(assessment);
    }

    @Transactional
    public RiskAssessmentResponse assessHomeRisk(
            UUID applicationId,
            HomeRiskRequest request) {

        PolicyApplication application = getApplication(applicationId);

        validateProduct(application, HOME_PRODUCT_CODE);

        RiskValidationResult result =
                homeRiskValidator.validate(request);

        RiskAssessment assessment =
                createAssessment(application, result);

        HomeRiskDetails details = new HomeRiskDetails();

        details.setRiskAssessment(assessment);
        details.setPropertyType(request.getPropertyType());
        details.setPropertyUsage(request.getPropertyUsage());
        details.setConstructionYear(request.getConstructionYear());
        details.setPropertyValue(request.getPropertyValue());
        details.setPropertyLocation(request.getPropertyLocation());
        details.setPreviousClaimsCount(request.getPreviousClaimsCount());

        homeRiskDetailsRepository.save(details);

        return toResponse(assessment);
    }

    private PolicyApplication getApplication(UUID applicationId) {

        return applicationRepository.findById(applicationId)
                .orElseThrow(
                        () -> new PolicyApplicationNotFoundException(
                                applicationId
                        )
                );
    }

    private void validateProduct(
            PolicyApplication application,
            String expectedProductCode) {

        String actualProductCode =
                application.getInsuranceProduct().getProductCode();

        if (!expectedProductCode.equalsIgnoreCase(actualProductCode)) {

            throw new IllegalArgumentException(
                    "Risk assessment for product "
                            + actualProductCode
                            + " cannot use validator for "
                            + expectedProductCode
            );
        }
    }

    private RiskAssessment createAssessment(
            PolicyApplication application,
            RiskValidationResult result) {

        int nextAssessmentNumber =
                riskAssessmentRepository
                        .findTopByApplication_IdOrderByAssessmentNumberDesc(
                                application.getId()
                        )
                        .map(assessment ->
                                assessment.getAssessmentNumber() + 1
                        )
                        .orElse(1);

        RiskAssessment assessment = new RiskAssessment();

        assessment.setApplication(application);
        assessment.setAssessmentNumber(nextAssessmentNumber);
        assessment.setOutcome(result.getOutcome());
        assessment.setRiskScore(result.getRiskScore());
        assessment.setReason(result.getReason());
        assessment.setAssessedBy("SYSTEM");

        RiskAssessment savedAssessment =
                riskAssessmentRepository.save(assessment);

        application.getRiskAssessments().add(savedAssessment);

        return savedAssessment;
    }

    private RiskAssessmentResponse toResponse(
            RiskAssessment assessment) {

        return new RiskAssessmentResponse(
                assessment.getId(),
                assessment.getApplication().getId(),
                assessment.getAssessmentNumber(),
                assessment.getOutcome(),
                assessment.getRiskScore(),
                assessment.getReason(),
                assessment.getAssessedBy(),
                assessment.getAssessedAt()
        );
    }
}