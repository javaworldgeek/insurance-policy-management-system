# Day 14 – Risk Assessment Architecture

## 1. Introduction

Risk assessment is a core capability in an insurance policy administration system.

It evaluates the risk associated with an insurance application before the underwriting and issuance stages.

Day 14 introduces a separate Risk Assessment domain to support Motor, Health and Home insurance products.

## 2. Architectural Objectives

- Keep risk information separate from PolicyApplication.
- Support product-specific risk attributes.
- Support multiple assessment attempts.
- Preserve assessment history.
- Use reusable validation interfaces.
- Centralize assessment persistence.
- Support individual insured-member information for Health insurance.

## 3. High-Level Architecture

```text
                    PolicyApplication
                           |
                           |
                    RiskValidationService
                           |
             +-------------+-------------+
             |             |             |
             v             v             v
        MotorRisk     HealthRisk      HomeRisk
        Validator     Validator       Validator
             |             |             |
             +-------------+-------------+
                           |
                           v
                  RiskValidationResult
                           |
                           v
                 RiskAssessment Entity
                           |
             +-------------+-------------+
             |             |             |
             v             v             v
          MotorRisk    HealthRisk     HomeRisk
           Details      Details        Details
                           |
                           v
                    PostgreSQL
```

## 4. Domain Model

The implementation uses five database tables.

### 4.1 risk_assessments

Stores common information for every risk assessment attempt.

Important fields:

| Field | Description |
|---|---|
| id | Risk assessment UUID |
| application_id | Related application |
| assessment_number | Assessment attempt number |
| outcome | ACCEPTED, REFERRED or REJECTED |
| risk_score | Optional risk score |
| reason | Assessment explanation |
| assessed_by | Assessment performer |
| assessed_at | Assessment timestamp |
| created_at | Record creation timestamp |
| updated_at | Record update timestamp |

A unique constraint exists on:

(application_id, assessment_number)

This prevents duplicate assessment numbers for the same application.

The risk score is constrained to the range 0–100.

### 4.2 motor_risk_details

Stores Motor-specific information.

Fields include:

- Vehicle registration number.
- Vehicle make.
- Vehicle model.
- Manufacturing year.
- Vehicle value.
- Vehicle usage.
- Previous claims count.

### 4.3 health_risk_details

Stores family-level Health insurance information.

Fields include:

- Number of insured members.
- Family medical declaration.
- Previous family claims count.

### 4.4 health_risk_members

Stores individual insured-member information.

Fields include:

- Member name.
- Relationship.
- Date of birth.
- Pre-existing conditions indicator.
- Previous claims count.

Supported relationship values:

- SELF
- SPOUSE
- CHILD
- PARENT

The family-level health details maintain a one-to-many relationship with individual members.

### 4.5 home_risk_details

Stores Home insurance information.

Fields include:

- Property type.
- Property usage.
- Construction year.
- Property value.
- Property location.
- Previous claims count.

Supported property types:

- APARTMENT
- INDEPENDENT_HOUSE

Supported property usages:

- RESIDENTIAL
- COMMERCIAL

## 5. Entity Relationships

The domain relationships are:

```text
PolicyApplication
       |
       | 1 : Many
       |
RiskAssessment
       |
       +--------------------+
       |                    |
       | 1 : 1              | 1 : 1
       |                    |
MotorRiskDetails      HealthRiskDetails
                            |
                            | 1 : Many
                            |
                     HealthRiskMember

RiskAssessment
       |
       | 1 : 1
       |
HomeRiskDetails
```

An application can have multiple risk assessment attempts.

Each assessment is associated with one product-specific detail record.

HealthRiskDetails can contain multiple HealthRiskMember records.

## 6. Why Separate Product-Specific Tables?

Motor, Health and Home insurance require different risk information.

A single table containing every possible field would introduce:

- Numerous nullable columns.
- Product-specific validation complexity.
- Poor separation of responsibilities.
- Difficult database maintenance.

Separate detail tables provide a normalized relational design.

## 7. Strategy Pattern

The Strategy Pattern is used to implement product-specific validation.

### RiskValidator Interface

```java
public interface RiskValidator<T> {

    String getSupportedProductCode();

    RiskValidationResult validate(T request);
}
```

Each validator implements the interface for a particular product.

| Implementation | Supported Product |
|---|---|
| MotorRiskValidator | MOTOR-COMP |
| HealthRiskValidator | HEALTH-FAM |
| HomeRiskValidator | HOME-PROT |

The central service selects the appropriate validator based on the insurance product code.

## 8. RiskValidationResult

The validator returns a common result containing:

- Outcome.
- Risk score.
- Reason.

This allows the central service to process different product validators using a consistent result structure.

## 9. RiskValidationService Responsibilities

RiskValidationService is responsible for:

1. Retrieving the application.
2. Validating the product code.
3. Selecting the corresponding product validator.
4. Executing risk validation.
5. Determining the next assessment number.
6. Creating the common RiskAssessment entity.
7. Persisting product-specific details.
8. Returning RiskAssessmentResponse.

The service provides separate methods:

```java
assessMotorRisk(UUID applicationId, MotorRiskRequest request);

assessHealthRisk(UUID applicationId, HealthRiskRequest request);

assessHomeRisk(UUID applicationId, HomeRiskRequest request);
```

These are service methods, not REST endpoints.

## 10. Assessment Number Management

The service retrieves the latest assessment number for the application.

The next assessment number is:

nextAssessmentNumber = latestAssessmentNumber + 1

For the first assessment:

assessmentNumber = 1

The database unique constraint protects against duplicate assessment numbers.

Concurrent attempts can still conflict when they calculate the same next number. The current implementation does not include a retry or locking strategy for this case.

## 11. Assessment History

Previous assessment records are retained.

Example:

| Application | Assessment Number | Outcome |
|---|---:|---|
| APP-2026-000001 | 1 | REFERRED |
| APP-2026-000001 | 2 | ACCEPTED |

This allows the system to maintain the history of risk evaluation attempts.

## 12. Transaction Management

Each risk assessment method is transactional.

The common assessment and its product-specific details are persisted within the same transaction.

Health assessment additionally persists all submitted member records through the configured JPA relationship.

## 13. Important Design Considerations

### Product-to-Detail Consistency

The service ensures that the selected product corresponds to the correct detail type.

For example, a Health product cannot be assessed using MotorRiskRequest.

### Health Member Consistency

The numberOfMembers field must match the number of submitted member records.

The service derives the member count from the submitted list.

### Historical Data

Risk assessment attempts are maintained as historical records.

Assessment history should not be casually deleted.

### Risk Score

The current risk scores are illustrative training values.

They are not calibrated actuarial scores or production underwriting decisions.

## 14. Future Enhancements

The following are not implemented in Day 14:

- Database-configurable risk rules.
- Configurable underwriting referral thresholds.
- Underwriter assignment.
- Underwriting approval and rejection workflow.
- Assessment concurrency retry.
- External risk data integrations.

The configurable rule engine is planned for Day 18.

## 15. Summary

The Risk Assessment architecture separates common assessment information from product-specific details.

The Strategy Pattern provides extensibility for additional insurance products, while the central RiskValidationService manages persistence and assessment history.