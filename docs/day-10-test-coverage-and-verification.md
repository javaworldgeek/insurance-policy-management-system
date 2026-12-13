# Day 10 - Test Coverage and Verification

## 1. Overview

Day 10 extends the automated testing foundation introduced in Day 09 by implementing integration testing with PostgreSQL Testcontainers.

The objective is to verify that the application works correctly across its persistence, service, and controller layers.

This document records the test execution approach, verification scenarios, JaCoCo coverage results, and build quality checks completed during Day 10.

## 2. Objectives

- Execute integration tests against PostgreSQL Testcontainers.
- Verify repository persistence operations.
- Validate service operations and metrics.
- Verify controller and REST API behavior.
- Execute the complete automated test suite.
- Generate JaCoCo coverage reports.
- Review uncovered application code.
- Verify the Maven build lifecycle.

## 3. Test Execution Environment

The following environment was used:

| Component | Version / Configuration |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Maven | 3.9.9 |
| Docker CLI | 27.3.1 |
| Testcontainers | 2.0.5 |
| PostgreSQL | 16 |
| JaCoCo | 0.8.13 |
| Operating System | Windows 11 |
| Docker Runtime | Docker Desktop with WSL2 |

Docker Engine was verified as running before executing the Testcontainers integration tests.

## 4. Test Coverage Scope

Day 10 introduced the following integration test classes.

| Test Class | Testing Scope |
|---|---|
| PostgresContainerConnectionTest | PostgreSQL container connectivity |
| CustomerRepositoryIntegrationTest | Repository and database operations |
| CustomerServiceIntegrationTest | Service operations and metrics |
| CustomerControllerIntegrationTest | REST API integration |
| HealthControllerTest | Application health endpoint |

The existing Day 09 automated tests were retained.

## 5. Repository Integration Test Results

`CustomerRepositoryIntegrationTest` contains seven test scenarios.

| Test Scenario | Expected Result |
|---|---|
| Save and retrieve customer | Passed |
| Find customer by ID | Passed |
| Retrieve all customers | Passed |
| Delete customer | Passed |
| Reject duplicate email | Passed |
| Verify creation timestamps | Passed |
| Verify update timestamp | Passed |

All seven repository integration tests passed.

## 6. Service Integration Test Results

`CustomerServiceIntegrationTest` contains six test scenarios.

| Test Scenario | Expected Result |
|---|---|
| Create customer | Passed |
| Verify generated ID and audit timestamps | Passed |
| Retrieve customer by ID | Passed |
| Handle missing customer | Passed |
| Retrieve all customers | Passed |
| Verify customer creation metric | Passed |

All six service integration tests passed.

## 7. Controller Integration Test Results

`CustomerControllerIntegrationTest` contains five test scenarios.

| Test Scenario | Expected Result |
|---|---|
| Create customer API | HTTP 201 |
| Retrieve customer by ID | HTTP 200 |
| Retrieve all customers | HTTP 200 |
| Retrieve unknown customer | HTTP 404 |
| Submit invalid customer request | HTTP 400 |

All five controller integration tests passed.

The tests verify actual Spring MVC request processing using MockMvc and the PostgreSQL Testcontainer.

## 8. PostgreSQL Container Connectivity

`PostgresContainerConnectionTest` verifies that Spring Boot can establish a connection to the PostgreSQL Testcontainer.

The test executes:

```sql
SELECT current_database()
```

The expected database name is:

`insurance_test_db`

The connectivity test passed successfully.

This confirms that Spring Boot can obtain the database connection details and communicate with the PostgreSQL container.

## 9. Health Endpoint Verification

`HealthControllerTest` verifies the application health endpoint.

Endpoint:

`GET /api/health`

Expected response:

- HTTP 200 OK.
- Application name: `Insurance Policy Management`.
- Status: `UP`.
- Success message confirming that the application is running.

The health endpoint integration test passed independently.

## 10. Running Individual Tests

Run the PostgreSQL connectivity test:

```powershell
mvn -Dtest=PostgresContainerConnectionTest test
```

Run repository integration tests:

```powershell
mvn -Dtest=CustomerRepositoryIntegrationTest test
```

Run service integration tests:

```powershell
mvn -Dtest=CustomerServiceIntegrationTest test
```

Run controller integration tests:

```powershell
mvn -Dtest=CustomerControllerIntegrationTest test
```

Run the health endpoint test:

```powershell
mvn -Dtest=HealthControllerTest test
```

## 11. Complete Maven Verification

Execute the complete verification lifecycle:

```powershell
mvn clean verify
```

This performs the following operations:

1. Cleans previous build output.
2. Compiles application source code.
3. Compiles test source code.
4. Executes automated tests.
5. Packages the application.
6. Generates the configured JaCoCo coverage report.

The complete verification lifecycle was executed successfully during Day 10.

## 12. JaCoCo Coverage Results

The JaCoCo report generated after the Day 10 health endpoint test showed:

| Metric | Result |
|---|---:|
| Instruction coverage | 99% |
| Branch coverage | 100% |
| Missed instructions | 5 |
| Missed branches | 0 |
| Missed lines | 2 |
| Missed methods | 1 |
| Missed classes | 0 |

The report showed The report showed 1,308 total instructions, with 5 instructions missed, and 185 branches, with none missed.

### Coverage observations

- All measured branches were covered.
- All classes were covered.
- Only a small number of instructions remained uncovered.
- The remaining uncovered method was associated with the application entry point.

Coverage percentages should be interpreted alongside the quality and relevance of the test scenarios.

## 13. JaCoCo Report Location

The HTML coverage report is generated at:

`target/site/jacoco/index.html`

Open the report in the default browser:

```powershell
Start-Process .\target\site\jacoco\index.html
```

The report provides coverage details at package, class, method, source line, instruction, and branch levels.

## 14. Day 10 Verification Summary

| Verification | Result |
|---|---|
| Docker environment | Successful |
| PostgreSQL Testcontainer startup | Successful |
| PostgreSQL connectivity | Successful |
| Repository integration tests | 7 passed |
| Service integration tests | 6 passed |
| Controller integration tests | 5 passed |
| Health endpoint test | Passed |
| Complete Maven verification | Successful |
| JaCoCo report generation | Successful |

The full Day 10 test suite was executed successfully. The exact final total test count should be taken from the final Maven Surefire output.

## 15. Code Quality Considerations

1. Use isolated test databases.
2. Keep test infrastructure under `src/test`.
3. Use actual PostgreSQL for database integration tests.
4. Use the smallest appropriate Spring testing configuration.
5. Validate successful and unsuccessful execution paths.
6. Verify database constraints.
7. Test important service behavior.
8. Validate API response status codes and payloads.
9. Review JaCoCo uncovered code.
10. Execute `mvn clean verify` before merging changes.

## 16. Conclusion

Day 10 introduced PostgreSQL Testcontainers and expanded the Insurance Policy Management System's automated testing capabilities.

Repository, service, controller, database connectivity, and health endpoint integration tests were implemented.

The complete Maven verification succeeded, and JaCoCo reported 99% instruction coverage and 100% branch coverage after the health endpoint test was added.

The project now has a stronger foundation for testing database-backed application behavior and validating interactions between different application layers.