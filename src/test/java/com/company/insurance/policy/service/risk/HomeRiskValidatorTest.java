package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.HomeRiskRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.*;

class HomeRiskValidatorTest {

    private HomeRiskValidator validator;

    @BeforeEach
    void setUp() {
        validator = new HomeRiskValidator();
    }

    @Test
    void shouldAcceptRecentResidentialApartmentWithoutClaims() {

        HomeRiskRequest request = createRequest(
                "APARTMENT",
                "RESIDENTIAL",
                Year.now().getValue() - 10,
                0
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(20), result.getRiskScore());
        assertEquals("Home risk assessment passed", result.getReason());
    }

    @Test
    void shouldReferPropertyOlderThanThirtyYears() {

        HomeRiskRequest request = createRequest(
                "INDEPENDENT_HOUSE",
                "RESIDENTIAL",
                Year.now().getValue() - 31,
                0
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(60), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "Property is more than 30 years old"
        ));
    }

    @Test
    void shouldAcceptPropertyExactlyThirtyYearsOld() {

        HomeRiskRequest request = createRequest(
                "INDEPENDENT_HOUSE",
                "RESIDENTIAL",
                Year.now().getValue() - 30,
                0
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(20), result.getRiskScore());
    }

    @Test
    void shouldReferCommercialProperty() {

        HomeRiskRequest request = createRequest(
                "APARTMENT",
                "COMMERCIAL",
                Year.now().getValue() - 5,
                0
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(70), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "Commercial property usage requires underwriting review"
        ));
    }

    @Test
    void shouldReferPropertyWithTwoOrMorePreviousClaims() {

        HomeRiskRequest request = createRequest(
                "INDEPENDENT_HOUSE",
                "RESIDENTIAL",
                Year.now().getValue() - 5,
                2
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(75), result.getRiskScore());
        assertTrue(result.getReason().contains(
                "Property has two or more previous insurance claims"
        ));
    }

    @Test
    void shouldAcceptPropertyWithExactlyOnePreviousClaim() {

        HomeRiskRequest request = createRequest(
                "APARTMENT",
                "RESIDENTIAL",
                Year.now().getValue() - 5,
                1
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(20), result.getRiskScore());
    }

    @Test
    void shouldCombineMultipleReferralReasons() {

        HomeRiskRequest request = createRequest(
                "INDEPENDENT_HOUSE",
                "COMMERCIAL",
                Year.now().getValue() - 35,
                3
        );

        RiskValidationResult result = validator.validate(request);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(BigDecimal.valueOf(75), result.getRiskScore());

        assertTrue(result.getReason().contains(
                "Property is more than 30 years old"
        ));
        assertTrue(result.getReason().contains(
                "Commercial property usage requires underwriting review"
        ));
        assertTrue(result.getReason().contains(
                "Property has two or more previous insurance claims"
        ));
    }

    @Test
    void shouldReturnSupportedProductCode() {

        assertEquals("HOME-PROT", validator.getSupportedProductCode());
    }

    private HomeRiskRequest createRequest(
            String propertyType,
            String propertyUsage,
            int constructionYear,
            int previousClaimsCount) {

        HomeRiskRequest request = new HomeRiskRequest();

        request.setPropertyType(propertyType);
        request.setPropertyUsage(propertyUsage);
        request.setConstructionYear(constructionYear);
        request.setPropertyValue(new BigDecimal("5000000.00"));
        request.setPropertyLocation("Coimbatore");
        request.setPreviousClaimsCount(previousClaimsCount);

        return request;
    }
}