package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.HealthRiskRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HealthRiskValidatorTest {

    private HealthRiskValidator validator;

    @BeforeEach
    void setUp() {
        validator = new HealthRiskValidator();
    }

    @Test
    void shouldAcceptFamilyWithNoMedicalHistoryOrClaims() {

        HealthRiskRequest request = createRequest(
                false,
                0,
                createMember("John", false, 0)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(20), result.getRiskScore());
        assertEquals("Health risk assessment passed", result.getReason());
    }

    @Test
    void shouldReferWhenFamilyMedicalDeclarationIsTrue() {

        HealthRiskRequest request = createRequest(
                true,
                0,
                createMember("John", false, 0)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(60), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "Family medical history requires underwriting review"
        ));
    }

    @Test
    void shouldReferWhenMemberHasPreExistingConditions() {

        HealthRiskRequest request = createRequest(
                false,
                0,
                createMember("John", true, 0)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(65), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "John has declared pre-existing medical conditions"
        ));
    }

    @Test
    void shouldReferWhenMemberHasTwoOrMorePreviousClaims() {

        HealthRiskRequest request = createRequest(
                false,
                0,
                createMember("John", false, 2)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(70), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "John has two or more previous claims"
        ));
    }

    @Test
    void shouldReferWhenFamilyHasTwoOrMorePreviousClaims() {

        HealthRiskRequest request = createRequest(
                false,
                2,
                createMember("John", false, 0)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(70), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "Family has two or more previous insurance claims"
        ));
    }

    @Test
    void shouldCombineMultipleReferralReasons() {

        HealthRiskRequest request = createRequest(
                true,
                2,
                createMember("John", true, 2),
                createMember("Mary", false, 0)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(70), result.getRiskScore());

        assertTrue(result.getReason().contains(
                "Family medical history requires underwriting review"
        ));
        assertTrue(result.getReason().contains(
                "John has declared pre-existing medical conditions"
        ));
        assertTrue(result.getReason().contains(
                "John has two or more previous claims"
        ));
        assertTrue(result.getReason().contains(
                "Family has two or more previous insurance claims"
        ));
    }

    @Test
    void shouldAcceptMemberWithExactlyOnePreviousClaim() {

        HealthRiskRequest request = createRequest(
                false,
                1,
                createMember("John", false, 1)
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(20), result.getRiskScore());
    }

    @Test
    void shouldReturnSupportedProductCode() {

        assertEquals("HEALTH-FAM", validator.getSupportedProductCode());
    }

    private HealthRiskRequest createRequest(
            boolean familyMedicalDeclaration,
            int previousFamilyClaimsCount,
            HealthRiskRequest.HealthRiskMemberRequest... members) {

        HealthRiskRequest request = new HealthRiskRequest();

        request.setFamilyMedicalDeclaration(familyMedicalDeclaration);
        request.setPreviousFamilyClaimsCount(previousFamilyClaimsCount);
        request.setMembers(List.of(members));

        return request;
    }

    private HealthRiskRequest.HealthRiskMemberRequest createMember(
            String name,
            boolean preExistingConditions,
            int previousClaimsCount) {

        HealthRiskRequest.HealthRiskMemberRequest member =
                new HealthRiskRequest.HealthRiskMemberRequest();

        member.setMemberName(name);
        member.setRelationship("SELF");
        member.setDateOfBirth(LocalDate.of(1990, 1, 1));
        member.setPreExistingConditions(preExistingConditions);
        member.setPreviousClaimsCount(previousClaimsCount);

        return member;
    }
}