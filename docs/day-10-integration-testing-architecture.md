# Day 10 - Integration Testing Architecture

## 1. Overview

Integration testing verifies that multiple application components work together correctly.

Day 10 extends the automated testing foundation introduced in Day 09 by testing application components against a real PostgreSQL database running inside a Docker container.

The objective is to validate persistence, service operations, REST API behavior, and Spring application integration.

## 2. Objectives

- Understand integration testing architecture.
- Identify the differences between unit and integration testing.
- Verify communication between Spring components.
- Execute database integration tests against PostgreSQL.
- Validate repository, service, and controller behavior.
- Understand the Testcontainers lifecycle.
- Improve confidence in application behavior.

## 3. Unit Testing vs Integration Testing

| Aspect | Unit Testing | Integration Testing |
|---|---|---|
| Scope | Individual class or method | Multiple connected components |
| Dependencies | Usually mocked | Real dependencies where required |
| Database | Usually not required | Real PostgreSQL container |
| Spring Context | Usually not required | Loaded depending on test type |
| Execution | Generally faster | Generally slower |
| Purpose | Validate isolated logic | Validate component interaction |

Both approaches are important. Integration testing complements unit testing rather than replacing it.

## 4. Integration Testing Architecture

The Day 10 architecture contains the following components:

### 4.1 Docker

Docker provides the container runtime required to execute PostgreSQL.

### 4.2 PostgreSQL Testcontainer

Testcontainers starts a disposable PostgreSQL 16 container for integration tests.

The database configuration is:

- Database: `insurance_test_db`
- Username: `test_user`
- Password: `test_password`
- Image: `postgres:16-alpine`

### 4.3 Spring Boot Test Context

Spring Boot loads the required application components and obtains database connection details through `@ServiceConnection`.

### 4.4 Repository Layer

Repository integration tests validate JPA persistence operations against PostgreSQL.

### 4.5 Service Layer

Service integration tests validate business operations together with repository persistence and metrics.

### 4.6 Controller Layer

Controller integration tests use MockMvc to validate HTTP requests, responses, validation, and exception handling.

## 5. Architecture Flow

The integration testing flow is:

```text
JUnit 5 Test Execution
          |
          v
Spring Boot Test Context
          |
          v
Testcontainers Configuration
          |
          v
Docker Engine
          |
          v
PostgreSQL 16 Container
          |
          v
Spring Data JPA / Hibernate
          |
          v
Customer Repository
          |
          v
Customer Service
          |
          v
Customer Controller
          |
          v
MockMvc API Verification
```

The individual test classes load only the Spring components appropriate for their testing scope.

## 6. Test Configuration

The shared PostgreSQL container configuration is located at:

`src/test/java/com/company/insurance/config/TestcontainersConfiguration.java`

The configuration uses:

- `@TestConfiguration`
- `@Bean`
- `@ServiceConnection`
- `PostgreSQLContainer`

The test configuration is imported into integration test classes using `@Import`.

This keeps test infrastructure separate from production application configuration.

## 7. Integration Testing Approaches

### 7.1 Repository Integration Testing

Repository integration tests use `@DataJpaTest`.

They validate:

- Saving records.
- Retrieving records.
- Updating records.
- Deleting records.
- Unique database constraints.
- Entity lifecycle timestamps.

The tests use PostgreSQL rather than an embedded database.

### 7.2 Service Integration Testing

Service integration tests load the JPA testing infrastructure and the actual service implementation.

They validate:

- Customer creation.
- Customer retrieval.
- Customer listing.
- Missing customer exceptions.
- Persistence behavior.
- Custom metrics.

A `SimpleMeterRegistry` is provided through test configuration to support the service's metrics dependency.

### 7.3 Controller Integration Testing

Controller integration tests use `@SpringBootTest` and `@AutoConfigureMockMvc`.

They validate:

- Customer creation API.
- Customer retrieval API.
- Customer listing API.
- HTTP status codes.
- JSON response payloads.
- Request validation.
- Global exception handling.

These tests use the real Spring application context and PostgreSQL Testcontainer.

## 8. Test Database Isolation

The integration tests use a dedicated PostgreSQL database rather than the normal development database.

Repository and service tests configure the Hibernate schema lifecycle using `create-drop`.

This allows the test schema to be created for the test context and dropped when the context is closed.

The production database configuration is not modified by this test-only setup.

## 9. Testcontainers Lifecycle

The general lifecycle is:

1. JUnit initiates the test execution.
2. Spring loads the required test configuration.
3. Testcontainers starts the PostgreSQL container.
4. Spring Boot obtains the container connection details.
5. The datasource establishes a database connection.
6. Tests execute against PostgreSQL.
7. Spring closes the test context when it is no longer required.
8. Testcontainers manages container cleanup.

Spring's test context caching may allow a container to remain available across multiple tests that share the same context. Container shutdown therefore depends on the lifecycle of the associated test context.

## 10. Important Testing Annotations

| Annotation | Purpose |
|---|---|
| `@Test` | Marks a test method |
| `@DataJpaTest` | Loads JPA testing infrastructure |
| `@SpringBootTest` | Loads the Spring application context |
| `@AutoConfigureTestDatabase` | Controls test database replacement |
| `@AutoConfigureMockMvc` | Configures MockMvc |
| `@TestConfiguration` | Defines additional test configuration |
| `@Import` | Imports test configuration |
| `@ServiceConnection` | Supplies container connection details to Spring Boot |

## 11. Running Integration Tests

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

Run all tests:

```powershell
mvn clean verify
```

Docker Desktop must be running for tests that use PostgreSQL Testcontainers.

## 12. Benefits

- Validates interaction between application layers.
- Tests actual PostgreSQL persistence behavior.
- Reduces dependency on local database configuration.
- Improves confidence in API and service integration.
- Identifies database-related issues earlier.
- Supports repeatable testing environments.
- Complements existing unit tests.

## 13. Conclusion

Day 10 extends the Insurance Policy Management System's testing architecture with PostgreSQL Testcontainers.

Repository, service, and controller integration tests validate important application behavior using real database infrastructure.

This approach provides stronger confidence in the integration between Spring Boot, Hibernate, PostgreSQL, and REST APIs.