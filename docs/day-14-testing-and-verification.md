# Day 14 – Testing and Verification

## 1. Introduction

Testing is an important part of the Day 14 New Business implementation.

The implementation uses unit tests and PostgreSQL integration tests to validate application creation, product eligibility and product-specific risk assessment.

The objective is to verify business logic independently and confirm that database relationships and persistence work correctly.

## 2. Testing Technologies

| Technology | Purpose |
|---|---|
| JUnit | Unit and integration test execution |
| Mockito | Mocking dependencies |
| Spring Boot Test | Spring application testing support |
| Spring Data JPA Test | Repository and persistence testing |
| Testcontainers | Temporary PostgreSQL database |
| PostgreSQL | Relational database validation |
| Maven Surefire | Automated test execution |
| JaCoCo | Test coverage measurement |

## 3. Unit Testing

### 3.1 ProductEligibilityServiceTest

Tests product eligibility validation.

Coverage includes:

- Eligible product.
- Inactive product.
- Requested date before effective date.
- Requested date after expiry.
- Coverage below minimum.
- Coverage above maximum.
- Start date exactly on effective date.
- Coverage equal to minimum.
- Coverage equal to maximum.
- Start date exactly on expiry date.

Total: 10 tests.

### 3.2 PolicyApplicationServiceTest

Tests New Business application creation.

Coverage includes:

- Successful application creation.
- Customer not found.
- Product not found.
- Inactive product.
- Product eligibility service invocation.
- Application number generation.
- Initial application status.
- Initial status history.

Total: 12 tests.

### 3.3 MotorRiskValidatorTest

Tests Motor risk validation.

Coverage includes:

- New vehicle accepted.
- Vehicle between 6 and 10 years accepted.
- Older vehicle referred.
- Three or more previous claims referred.
- Commercial usage referred.
- Multiple referral reasons.
- Boundary at 5 years.
- Boundary at 10 years.
- Product code identification.

Total: 9 tests.

### 3.4 HealthRiskValidatorTest

Tests Health risk validation.

Coverage includes:

- Clean family profile accepted.
- Family medical declaration.
- Member pre-existing conditions.
- Member previous claims.
- Family previous claims.
- Multiple referral reasons.
- Boundary for one previous claim.
- Product code identification.

Total: 8 tests.

### 3.5 HomeRiskValidatorTest

Tests Home risk validation.

Coverage includes:

- Recent residential apartment accepted.
- Property older than 30 years referred.
- Boundary at 30 years.
- Commercial usage referred.
- Two or more previous claims referred.
- Boundary for one previous claim.
- Multiple referral reasons.
- Product code identification.

Total: 8 tests.

### 3.6 RiskValidationServiceTest

Tests central risk assessment orchestration.

Coverage includes:

- Successful Motor assessment.
- Successful Health assessment.
- Successful Home assessment.
- Assessment number incrementing.
- Application not found.
- Motor request against Health product.
- Health request against Motor product.
- Home request against Motor product.

Total: 8 tests.

## 4. Integration Testing

Integration testing verifies the application and risk assessment persistence using PostgreSQL through Testcontainers.

### 4.1 PolicyApplicationIntegrationTest

Verifies:

- Successful application creation.
- Application record persistence.
- Initial status history persistence.
- Unknown customer handling.
- Unknown product handling.
- Inactive product handling.

Total: 4 tests.

### 4.2 RiskValidationIntegrationTest

Verifies:

- Motor assessment and detail persistence.
- Health assessment and individual member persistence.
- Home assessment and detail persistence.
- Multiple assessment attempts for the same application.

Total: 4 tests.

## 5. Testcontainers Database Initialization

The integration tests use a temporary PostgreSQL database.

The test configuration is:

```yaml
spring:
  jpa:
    open-in-view: false

  sql:
    init:
      mode: always
      schema-locations:
        - classpath:db/schema.sql
        - classpath:db/day14-risk-assessment-schema.sql
```

The initialization order is important:

1. schema.sql creates the existing application tables.
2. day14-risk-assessment-schema.sql creates the five risk assessment tables.
3. Hibernate uses ddl-auto=none.
4. Tests execute against the temporary PostgreSQL database.

The risk assessment schema is therefore available in Testcontainers without enabling Hibernate-generated DDL.

## 6. Database Verification

The integration tests validate the following database relationships:

- PolicyApplication to RiskAssessment.
- RiskAssessment to MotorRiskDetails.
- RiskAssessment to HealthRiskDetails.
- HealthRiskDetails to HealthRiskMember.
- RiskAssessment to HomeRiskDetails.

They also verify the persistence of multiple assessment attempts.

## 7. Running Tests

### Run the complete test suite

```powershell
.\mvnw.cmd test
```

### Run the Motor validator tests

```powershell
.\mvnw.cmd -Dtest=MotorRiskValidatorTest test
```

### Run the Health validator tests

```powershell
.\mvnw.cmd -Dtest=HealthRiskValidatorTest test
```

### Run the Home validator tests

```powershell
.\mvnw.cmd -Dtest=HomeRiskValidatorTest test
```

### Run risk service unit tests

```powershell
.\mvnw.cmd -Dtest=RiskValidationServiceTest test
```

### Run risk integration tests

```powershell
.\mvnw.cmd -Dtest=RiskValidationIntegrationTest test
```

## 8. Final Verification Results

The completed Day 14 implementation was verified using the full Maven test suite.

| Metric | Result |
|---|---:|
| Total tests | 182 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |

The full regression test execution completed successfully on 20 December 2026.

## 9. CI/CD Verification

The Day 14 feature branch was pushed to GitHub.

The GitHub Actions workflow completed successfully.

Verified pipeline activities:

- Maven build.
- Automated test execution.
- Application packaging.
- Build artifact validation.
- Docker image build and publish.

The DEV deployment simulation was skipped.

## 10. Known Limitations

The following limitations remain:

- Risk rules use illustrative Java-based logic.
- Risk scores are not production actuarial scores.
- Automatic rejection rules are not implemented in the product validators.
- Underwriting decision management is not implemented.
- Concurrent assessment numbering does not yet have retry or locking protection.
- Formal database migration management is planned for Day 25.

These limitations are documented to distinguish the completed training implementation from future production capabilities.

## 11. Summary

Day 14 completed with 182 automated tests passing and no failures or errors.

Both unit and PostgreSQL integration testing validate the New Business application foundation and product-specific risk assessment capabilities.