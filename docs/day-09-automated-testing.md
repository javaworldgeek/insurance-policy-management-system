
# Day 09 – Automated Testing and Code Coverage

## 1. Overview

Day 09 focuses on introducing automated testing and code coverage measurement into the Insurance Policy Management System.

The objective is to improve application reliability, validate business logic, verify API behavior, test persistence operations, and measure test coverage.

The testing implementation uses JUnit 5, Mockito, Spring Boot Test, MockMvc, Spring Data JPA Test, and JaCoCo.

## 2. Objectives

- Understand automated testing in Spring Boot applications.
- Implement unit tests using JUnit 5.
- Mock dependencies using Mockito.
- Test REST controllers using MockMvc.
- Test repository operations using Spring Data JPA Test.
- Validate entity lifecycle callbacks.
- Test DTO behavior.
- Test request logging and correlation ID handling.
- Generate code coverage reports using JaCoCo.
- Integrate automated testing into the Maven build lifecycle.

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.2.0 | Application framework |
| JUnit 5 | Unit testing framework |
| Mockito | Dependency mocking |
| Spring Boot Test | Spring application testing |
| MockMvc | REST controller testing |
| Spring Data JPA Test | Repository integration testing |
| PostgreSQL | Database integration |
| JaCoCo 0.8.13 | Code coverage measurement |
| Maven | Build and test execution |

## 4. Testing Architecture

The project uses multiple testing levels.

### 4.1 Unit Testing

Unit tests validate individual classes and their business logic independently.

Examples:
- CustomerServiceTest
- InsuranceProductServiceTest
- PolicyApplicationServiceTest
- PolicyServiceTest
- Customer360ServiceTest

Mockito is used to isolate service classes from their dependencies.

### 4.2 Controller Testing

Controller tests validate REST API behavior through MockMvc.

Examples:
- CustomerControllerTest
- InsuranceProductControllerTest
- PolicyApplicationControllerTest

The tests validate HTTP responses, status codes, JSON payloads, and request validation.

### 4.3 Repository Testing

Repository integration tests validate persistence operations against PostgreSQL.

Example:
- CustomerRepositoryTest

The tests validate save, find, delete, unique constraints, generated identifiers, and entity timestamps.

### 4.4 Entity Testing

Entity tests validate JPA lifecycle callbacks such as:

- @PrePersist
- @PreUpdate

### 4.5 DTO Testing

DTO tests validate constructors, getters, setters, and data mapping structures.

### 4.6 Filter Testing

RequestLoggingFilterTest validates:

- Correlation ID generation.
- Valid correlation ID handling.
- Invalid correlation ID handling.
- Response correlation ID headers.
- Request processing.
- MDC cleanup.

## 5. Testing Frameworks

### JUnit 5

JUnit 5 provides the test execution framework.

Common annotations:

- @Test
- @BeforeEach
- @AfterEach
- @DisplayName
- @ExtendWith

### Mockito

Mockito isolates the class under test from external dependencies.

Common operations:

- @Mock
- @InjectMocks
- when()
- thenReturn()
- thenThrow()
- verify()
- ArgumentCaptor

### Spring Boot Test

Spring Boot Test provides application testing support.

Important testing annotations:

- @WebMvcTest
- @DataJpaTest
- @SpringBootTest

### MockMvc

MockMvc tests HTTP requests without starting an actual HTTP server.

### JaCoCo

JaCoCo measures executed instructions, branches, lines, methods, and classes.

## 6. JaCoCo Configuration

JaCoCo is integrated into the Maven build lifecycle.

The plugin prepares the Java agent during test execution and generates an HTML coverage report.

Coverage report location:

    target/site/jacoco/index.html

Open the report using:

    start target/site/jacoco/index.html

## 7. Running Automated Tests

Run all tests:

    mvn test

Run a specific test class:

    mvn -Dtest=CustomerServiceTest test

Run the complete verification lifecycle:

    mvn clean verify

The clean verify command cleans previous build output, compiles the application, executes tests, packages the application, and generates the configured JaCoCo report.

## 8. Test Results

The completed automated test execution produced the following results:

| Metric | Result |
|---|---:|
| Total tests | 102 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |

## 9. Code Coverage Results

The overall JaCoCo report showed:

| Metric | Result |
|---|---:|
| Instruction coverage | 98% |
| Branch coverage | 50% |

The RequestLoggingFilter achieved:

| Metric | Result |
|---|---:|
| Instruction coverage | 100% |
| Branch coverage | 100% |
| Missed instructions | 0 |
| Missed branches | 0 |

These results demonstrate complete coverage of the filter's measured execution paths.

## 10. Benefits

- Improves application reliability.
- Detects regressions early.
- Validates business logic independently.
- Verifies REST API behavior.
- Validates database persistence operations.
- Measures testing effectiveness.
- Provides confidence during code changes and releases.

## 11. Conclusion

Day 09 introduced automated testing and code coverage measurement into the Insurance Policy Management System.

The project now includes unit tests, controller tests, repository integration tests, entity tests, DTO tests, and filter tests.

The complete Maven verification completed successfully with 102 tests passing and no failures.

JaCoCo provides visibility into the application's test coverage and identifies areas requiring additional testing.