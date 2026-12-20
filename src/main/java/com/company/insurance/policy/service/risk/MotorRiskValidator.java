package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.MotorRiskRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Component
public class MotorRiskValidator
        implements RiskValidator<MotorRiskRequest> {

    private static final String PRODUCT_CODE = "MOTOR-COMP";

    @Override
    public String getSupportedProductCode() {
        return PRODUCT_CODE;
    }

    @Override
    public RiskValidationResult validate(MotorRiskRequest request) {

        int currentYear = Year.now().getValue();

        int vehicleAge = currentYear - request.getManufacturingYear();

        List<String> referralReasons = new ArrayList<>();

        BigDecimal riskScore = BigDecimal.valueOf(20);

        if (vehicleAge > 10) {
            referralReasons.add("Vehicle is more than 10 years old");
            riskScore = BigDecimal.valueOf(65);
        } else if (vehicleAge > 5) {
            riskScore = BigDecimal.valueOf(40);
        }

        if (request.getPreviousClaimsCount() >= 3) {
            referralReasons.add("Vehicle has three or more previous claims");
            riskScore = riskScore.max(BigDecimal.valueOf(75));
        }

        if ("COMMERCIAL".equalsIgnoreCase(request.getVehicleUsage())) {
            referralReasons.add("Commercial vehicle usage requires underwriting review");
            riskScore = riskScore.max(BigDecimal.valueOf(70));
        }

        if (!referralReasons.isEmpty()) {
            return new RiskValidationResult(
                    "REFERRED",
                    riskScore,
                    String.join("; ", referralReasons)
            );
        }

        return new RiskValidationResult(
                "ACCEPTED",
                riskScore,
                "Motor risk assessment passed"
        );
    }
}