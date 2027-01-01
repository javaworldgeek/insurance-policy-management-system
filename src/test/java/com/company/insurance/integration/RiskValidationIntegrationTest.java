package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.policy.dto.*;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.repository.CustomerRepository;
import com.company.insurance.policy.repository.InsuranceProductRepository;
import com.company.insurance.policy.repository.PolicyApplicationRepository;
import com.company.insurance.policy.repository.RiskAssessmentRepository;
import com.company.insurance.policy.service.PolicyApplicationService;
import com.company.insurance.policy.service.ProductEligibilityService;
import com.company.insurance.policy.service.RiskValidationService;
import com.company.insurance.policy.service.risk.MotorRiskValidator;
import com.company.insurance.policy.service.risk.HealthRiskValidator;
import com.company.insurance.policy.service.risk.HomeRiskValidator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        TestcontainersConfiguration.class,
        PolicyApplicationService.class,
        ProductEligibilityService.class,
        RiskValidationService.class,
        MotorRiskValidator.class,
        HealthRiskValidator.class,
        HomeRiskValidator.class
})
class RiskValidationIntegrationTest {

    @Autowired
    private RiskValidationService riskValidationService;

    @Autowired
    private PolicyApplicationService policyApplicationService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private InsuranceProductRepository insuranceProductRepository;

    @Autowired
    private RiskAssessmentRepository riskAssessmentRepository;

    @Autowired
    private PolicyApplicationRepository policyApplicationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPersistMotorRiskAssessmentAndDetails() {

        // Arrange
        UUID applicationId = createApplication("MOTOR-COMP");

        MotorRiskRequest request = createMotorRequest();

        // Act
        RiskAssessmentResponse response =
                riskValidationService.assessMotorRisk(
                        applicationId,
                        request
                );

        riskAssessmentRepository.flush();

        // Assert: common risk assessment
        Integer assessmentCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM risk_assessments
                WHERE application_id = ?
                  AND outcome = ?
                """,
                Integer.class,
                applicationId,
                response.getOutcome()
        );

        assertThat(assessmentCount).isEqualTo(1);

        // Assert: motor-specific details
        Integer motorDetailsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM motor_risk_details d
                JOIN risk_assessments r
                  ON r.id = d.risk_assessment_id
                WHERE r.application_id = ?
                  AND d.vehicle_registration_number = ?
                """,
                Integer.class,
                applicationId,
                "TN38AB1234"
        );

        assertThat(motorDetailsCount).isEqualTo(1);
        assertThat(response.getAssessmentNumber()).isEqualTo(1);
    }

    @Test
    void shouldPersistHealthRiskAssessmentAndAllMembers() {

        // Arrange
        UUID applicationId = createApplication("HEALTH-FAM");

        HealthRiskRequest request = createHealthRequest();

        // Act
        RiskAssessmentResponse response =
                riskValidationService.assessHealthRisk(
                        applicationId,
                        request
                );

        riskAssessmentRepository.flush();

        // Assert: common assessment
        Integer assessmentCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM risk_assessments
                WHERE application_id = ?
                """,
                Integer.class,
                applicationId
        );

        assertThat(assessmentCount).isEqualTo(1);

        // Assert: family-level details
        Integer healthDetailsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM health_risk_details d
                JOIN risk_assessments r
                  ON r.id = d.risk_assessment_id
                WHERE r.application_id = ?
                  AND d.number_of_members = 2
                """,
                Integer.class,
                applicationId
        );

        assertThat(healthDetailsCount).isEqualTo(1);

        // Assert: individual members
        Integer memberCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM health_risk_members m
                JOIN health_risk_details d
                  ON d.id = m.health_risk_detail_id
                JOIN risk_assessments r
                  ON r.id = d.risk_assessment_id
                WHERE r.application_id = ?
                """,
                Integer.class,
                applicationId
        );

        assertThat(memberCount).isEqualTo(2);
        assertThat(response.getAssessmentNumber()).isEqualTo(1);
    }

    @Test
    void shouldPersistHomeRiskAssessmentAndDetails() {

        // Arrange
        UUID applicationId = createApplication("HOME-PROT");

        HomeRiskRequest request = createHomeRequest();

        // Act
        RiskAssessmentResponse response =
                riskValidationService.assessHomeRisk(
                        applicationId,
                        request
                );

        riskAssessmentRepository.flush();

        // Assert: common assessment
        Integer assessmentCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM risk_assessments
                WHERE application_id = ?
                """,
                Integer.class,
                applicationId
        );

        assertThat(assessmentCount).isEqualTo(1);

        // Assert: home-specific details
        Integer homeDetailsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM home_risk_details d
                JOIN risk_assessments r
                  ON r.id = d.risk_assessment_id
                WHERE r.application_id = ?
                  AND d.property_type = 'APARTMENT'
                """,
                Integer.class,
                applicationId
        );

        assertThat(homeDetailsCount).isEqualTo(1);
        assertThat(response.getAssessmentNumber()).isEqualTo(1);
    }

    @Test
    void shouldIncrementAssessmentNumberForRepeatedAssessments() {

        // Arrange
        UUID applicationId = createApplication("MOTOR-COMP");

        MotorRiskRequest request = createMotorRequest();

        // Act
        RiskAssessmentResponse firstResponse =
                riskValidationService.assessMotorRisk(
                        applicationId,
                        request
                );

        RiskAssessmentResponse secondResponse =
                riskValidationService.assessMotorRisk(
                        applicationId,
                        request
                );

        riskAssessmentRepository.flush();

        // Assert: sequential assessment numbers
        assertThat(firstResponse.getAssessmentNumber()).isEqualTo(1);
        assertThat(secondResponse.getAssessmentNumber()).isEqualTo(2);

        // Assert: both historical assessments retained
        Integer assessmentCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM risk_assessments
                WHERE application_id = ?
                """,
                Integer.class,
                applicationId
        );

        assertThat(assessmentCount).isEqualTo(2);

        Integer motorDetailsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM motor_risk_details d
                JOIN risk_assessments r
                  ON r.id = d.risk_assessment_id
                WHERE r.application_id = ?
                """,
                Integer.class,
                applicationId
        );

        assertThat(motorDetailsCount).isEqualTo(2);
    }

    private UUID createApplication(String productCode) {

        Customer customer = new Customer(
                "Risk",
                "Integration",
                "risk-" + UUID.randomUUID() + "@example.com",
                "9876543210"
        );

        customer = customerRepository.saveAndFlush(customer);

        InsuranceProduct product = new InsuranceProduct();

        product.setProductCode(productCode);
        product.setProductName("Risk Integration Product");
        product.setPremiumRate(new BigDecimal("0.012500"));

        product.setMinimumCoverageAmount(
                new BigDecimal("100000.00")
        );

        product.setMaximumCoverageAmount(
                new BigDecimal("50000000.00")
        );

        product.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        product.setEffectiveTo(null);
        product.setActive(true);

        product = insuranceProductRepository.saveAndFlush(product);

        PolicyApplicationRequest request =
                new PolicyApplicationRequest(
                        customer.getId(),
                        product.getId(),
                        LocalDate.of(2027, 1, 1),
                        LocalDate.of(2027, 12, 31),
                        new BigDecimal("5000000.00")
                );

        return policyApplicationService
                .createApplication(request)
                .getId();
    }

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

        request.setMembers(List.of(firstMember, secondMember));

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