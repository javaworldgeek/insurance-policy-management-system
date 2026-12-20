
package com.company.insurance.policy.service.risk;

import com.company.insurance.policy.dto.HealthRiskRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class HealthRiskValidator
        implements RiskValidator<HealthRiskRequest> {

    private static final String PRODUCT_CODE = "HEALTH-FAM";

    @Override
    public String getSupportedProductCode() {
        return PRODUCT_CODE;
    }

    @Override
    public RiskValidationResult validate(HealthRiskRequest request) {

        List<String> referralReasons = new ArrayList<>();

        BigDecimal riskScore = BigDecimal.valueOf(20);

        // 1. Family medical declaration

        if (Boolean.TRUE.equals(
                request.getFamilyMedicalDeclaration())) {

            referralReasons.add(
                    "Family medical history requires underwriting review"
            );

            riskScore = riskScore.max(
                    BigDecimal.valueOf(60)
            );
        }

        // 2. Previous family claims

        if (request.getPreviousFamilyClaimsCount() >= 2) {

            referralReasons.add(
                    "Family has two or more previous insurance claims"
            );

            riskScore = riskScore.max(
                    BigDecimal.valueOf(70)
            );
        }

        // 3. Individual member assessment

        for (HealthRiskRequest.HealthRiskMemberRequest member
                : request.getMembers()) {

            if (Boolean.TRUE.equals(
                    member.getPreExistingConditions())) {

                referralReasons.add(
                        member.getMemberName()
                                + " has declared pre-existing medical conditions"
                );

                riskScore = riskScore.max(
                        BigDecimal.valueOf(65)
                );
            }

            if (member.getPreviousClaimsCount() >= 2) {

                referralReasons.add(
                        member.getMemberName()
                                + " has two or more previous claims"
                );

                riskScore = riskScore.max(
                        BigDecimal.valueOf(70)
                );
            }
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
                "Health risk assessment passed"
        );
    }
}