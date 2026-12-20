package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.MotorRiskRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.*;

class MotorRiskValidatorTest {

    private MotorRiskValidator motorRiskValidator;

    private MotorRiskRequest motorRiskRequest;

    @BeforeEach
    void setUp() {

        motorRiskValidator = new MotorRiskValidator();

        motorRiskRequest = new MotorRiskRequest();

        motorRiskRequest.setVehicleRegistrationNumber("TN38AB1234");
        motorRiskRequest.setVehicleMake("Hyundai");
        motorRiskRequest.setVehicleModel("Creta");

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 3
        );

        motorRiskRequest.setVehicleValue(
                new BigDecimal("1200000.00")
        );

        motorRiskRequest.setVehicleUsage("PRIVATE");

        motorRiskRequest.setPreviousClaimsCount(0);
    }

    // 1. New vehicle with no previous claims

    @Test
    void shouldAcceptNewVehicleWithNoClaims() {

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(
                new BigDecimal("20"),
                result.getRiskScore()
        );
    }

    // 2. Vehicle aged 8 years

    @Test
    void shouldAcceptVehicleAgedEightYears() {

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 8
        );

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(
                new BigDecimal("40"),
                result.getRiskScore()
        );
    }

    // 3. Vehicle older than 10 years

    @Test
    void shouldReferVehicleOlderThanTenYears() {

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 12
        );

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(
                new BigDecimal("65"),
                result.getRiskScore()
        );

        assertTrue(result.getReason().contains(
                "more than 10 years old"
        ));
    }

    // 4. Three or more previous claims

    @Test
    void shouldReferVehicleWithThreeOrMoreClaims() {

        motorRiskRequest.setPreviousClaimsCount(3);

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(
                new BigDecimal("75"),
                result.getRiskScore()
        );

        assertTrue(result.getReason().contains(
                "three or more previous claims"
        ));
    }

    // 5. Commercial vehicle usage

    @Test
    void shouldReferCommercialVehicle() {

        motorRiskRequest.setVehicleUsage("COMMERCIAL");

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(
                new BigDecimal("70"),
                result.getRiskScore()
        );
    }

    // 6. Multiple referral conditions

    @Test
    void shouldCombineMultipleReferralReasons() {

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 12
        );

        motorRiskRequest.setPreviousClaimsCount(3);
        motorRiskRequest.setVehicleUsage("COMMERCIAL");

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("REFERRED", result.getOutcome());
        assertEquals(
                new BigDecimal("75"),
                result.getRiskScore()
        );

        assertTrue(result.getReason().contains(
                "more than 10 years old"
        ));

        assertTrue(result.getReason().contains(
                "three or more previous claims"
        ));

        assertTrue(result.getReason().contains(
                "Commercial vehicle usage"
        ));
    }

    // 7. Vehicle exactly 5 years old

    @Test
    void shouldAcceptVehicleExactlyFiveYearsOld() {

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 5
        );

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(
                new BigDecimal("20"),
                result.getRiskScore()
        );
    }

    // 8. Vehicle exactly 10 years old

    @Test
    void shouldAcceptVehicleExactlyTenYearsOld() {

        motorRiskRequest.setManufacturingYear(
                Year.now().getValue() - 10
        );

        RiskValidationResult result =
                motorRiskValidator.validate(motorRiskRequest);

        assertEquals("ACCEPTED", result.getOutcome());
        assertEquals(
                new BigDecimal("40"),
                result.getRiskScore()
        );
    }

    // 9. Verify supported product code

    @Test
    void shouldReturnSupportedProductCode() {

        assertEquals(
                "MOTOR-COMP",
                motorRiskValidator.getSupportedProductCode()
        );
    }
}