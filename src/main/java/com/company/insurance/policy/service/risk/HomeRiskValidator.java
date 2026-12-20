package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.HomeRiskRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Component
public class HomeRiskValidator
        implements RiskValidator<HomeRiskRequest> {

    private static final String PRODUCT_CODE = "HOME-PROT";

    @Override
    public String getSupportedProductCode() {
        return PRODUCT_CODE;
    }

    @Override
    public RiskValidationResult validate(HomeRiskRequest request) {

        int currentYear = Year.now().getValue();

        int propertyAge = currentYear - request.getConstructionYear();

        List<String> referralReasons = new ArrayList<>();

        BigDecimal riskScore = BigDecimal.valueOf(20);

        // 1. Property age assessment

        if (propertyAge > 30) {

            referralReasons.add(
                    "Property is more than 30 years old"
            );

            riskScore = riskScore.max(
                    BigDecimal.valueOf(60)
            );
        }

        // 2. Property usage assessment

        if ("COMMERCIAL".equalsIgnoreCase(
                request.getPropertyUsage())) {

            referralReasons.add(
                    "Commercial property usage requires underwriting review"
            );

            riskScore = riskScore.max(
                    BigDecimal.valueOf(70)
            );
        }

        // 3. Previous claims assessment

        if (request.getPreviousClaimsCount() >= 2) {

            referralReasons.add(
                    "Property has two or more previous insurance claims"
            );

            riskScore = riskScore.max(
                    BigDecimal.valueOf(75)
            );
        }

        // 4. Final assessment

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
                "Home risk assessment passed"
        );
    }
}