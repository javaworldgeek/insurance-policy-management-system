# Day 14 – Product-Specific Risk Validation

## 1. Introduction

Different insurance products require different risk evaluation criteria.

Motor insurance evaluates vehicle-related exposure.

Health insurance evaluates family and individual medical disclosures.

Home insurance evaluates property-related exposure.

Day 14 introduces separate validators for each product using the Strategy Pattern.

## 2. Motor Risk Validation

### 2.1 Product Code

MOTOR-COMP

### 2.2 Input Attributes

MotorRiskRequest captures:

- Vehicle registration number.
- Vehicle make.
- Vehicle model.
- Manufacturing year.
- Vehicle value.
- Vehicle usage.
- Previous claims count.

### 2.3 Implemented Rules

The current illustrative rules are:

| Condition | Risk Score | Outcome |
|---|---:|---|
| Vehicle age up to 5 years | 20 | ACCEPTED |
| Vehicle age 6–10 years | 40 | ACCEPTED |
| Vehicle age greater than 10 years | 65 | REFERRED |
| Previous claims count >= 3 | At least 75 | REFERRED |
| Commercial vehicle usage | At least 70 | REFERRED |

When multiple referral conditions apply, the validator combines their explanations and uses the highest applicable score.

### 2.4 Examples

Example 1 – New vehicle:

- Vehicle age: 2 years.
- Previous claims: 0.
- Usage: PRIVATE.

Result: ACCEPTED.

Example 2 – Older vehicle:

- Vehicle age: 12 years.
- Previous claims: 0.
- Usage: PRIVATE.

Result: REFERRED.

Example 3 – Multiple risk indicators:

- Vehicle age: 12 years.
- Previous claims: 3.
- Usage: COMMERCIAL.

Result: REFERRED, with multiple reasons.

## 3. Health Risk Validation

### 3.1 Product Code

HEALTH-FAM

### 3.2 Input Attributes

HealthRiskRequest captures family-level information:

- Family medical declaration.
- Previous family claims count.
- Individual insured-member records.

Each HealthRiskMemberRequest captures:

- Member name.
- Relationship.
- Date of birth.
- Pre-existing conditions indicator.
- Previous claims count.

The implementation supports multiple members within a family application.

### 3.3 Implemented Rules

| Condition | Risk Score | Outcome |
|---|---:|---|
| No referral indicators | 20 | ACCEPTED |
| Family medical declaration is true | At least 60 | REFERRED |
| Previous family claims >= 2 | At least 70 | REFERRED |
| Any member has pre-existing conditions | At least 65 | REFERRED |
| Any member has previous claims >= 2 | At least 70 | REFERRED |

When multiple referral conditions apply, the validator combines the reasons and selects the highest applicable score.

### 3.4 Examples

Example 1 – Clean family profile:

- Family medical declaration: false.
- Previous family claims: 0.
- No member has pre-existing conditions.
- No member has previous claims.

Result: ACCEPTED.

Example 2 – Member with pre-existing conditions:

- Family medical declaration: false.
- One member has pre-existing conditions.

Result: REFERRED.

Example 3 – Multiple family risk indicators:

- Family medical declaration: true.
- Previous family claims: 2.
- One member has previous claims: 2.

Result: REFERRED, with combined reasons.

## 4. Home Risk Validation

### 4.1 Product Code

HOME-PROT

### 4.2 Input Attributes

HomeRiskRequest captures:

- Property type.
- Property usage.
- Construction year.
- Property value.
- Property location.
- Previous claims count.

### 4.3 Implemented Rules

| Condition | Risk Score | Outcome |
|---|---:|---|
| Property age up to 30 years, residential usage and fewer than 2 claims | 20 | ACCEPTED |
| Property age greater than 30 years | At least 60 | REFERRED |
| Commercial usage | At least 70 | REFERRED |
| Previous claims >= 2 | At least 75 | REFERRED |

Multiple referral indicators are combined into the assessment reason.

### 4.4 Examples

Example 1 – Residential apartment:

- Property age: 10 years.
- Usage: RESIDENTIAL.
- Previous claims: 0.

Result: ACCEPTED.

Example 2 – Older property:

- Property age: 35 years.
- Usage: RESIDENTIAL.
- Previous claims: 0.

Result: REFERRED.

Example 3 – Commercial property with claims:

- Property age: 15 years.
- Usage: COMMERCIAL.
- Previous claims: 2.

Result: REFERRED, with multiple reasons.

## 5. Risk Score Interpretation

The current implementation uses illustrative scores between 0 and 100.

These values are used to demonstrate the validation framework.

They are not:

- Actuarially calibrated scores.
- Regulatory underwriting thresholds.
- Production pricing inputs.
- Final underwriting decisions.

The current implementation does not provide a configurable scoring model.

## 6. ACCEPTED, REFERRED and REJECTED

### ACCEPTED

The risk passed the implemented product-specific validation rules.

It does not represent final policy approval or issuance.

### REFERRED

The risk contains one or more indicators requiring additional underwriting review.

A referral is not an approval.

The application must not bypass mandatory underwriting approval.

### REJECTED

The common assessment domain supports a REJECTED outcome.

However, the current Motor, Health and Home validators do not implement automatic rejection rules.

## 7. Validation Responsibility

Each validator focuses only on product-specific risk assessment.

ProductEligibilityService remains responsible for:

- Product active status.
- Product effective dates.
- Minimum coverage.
- Maximum coverage.

This separation prevents product eligibility rules from becoming mixed with risk evaluation rules.

## 8. Testing Strategy

Each validator has dedicated unit tests covering:

- Accepted scenarios.
- Referral scenarios.
- Boundary conditions.
- Multiple referral indicators.
- Product code identification.

The service layer has additional tests covering:

- Correct validator invocation.
- Assessment persistence.
- Assessment number incrementing.
- Missing application handling.
- Product and request mismatch.

## 9. Future Enhancements

Planned enhancements include:

- Configurable risk thresholds.
- Database-driven product risk rules.
- Underwriting referral management.
- Underwriter assignment.
- Risk score configuration.
- Additional risk data sources.

The configurable rule engine is planned for Day 18.

## 10. Summary

Product-specific risk validation provides an extensible foundation for evaluating Motor, Health and Home insurance applications.

Each validator has independent logic, while RiskValidationService maintains a consistent assessment and persistence process.