# Day 10 - Repository and Service Integration Testing

## 1. Overview

Day 10 introduces repository and service integration testing using PostgreSQL Testcontainers.

The objective is to verify that the Customer repository and Customer service work correctly with a real PostgreSQL database.

Unlike isolated unit tests, these integration tests validate persistence operations, entity lifecycle behavior, service logic, exception handling, and custom metrics.

## 2. Objectives

- Test repository operations against PostgreSQL.
- Validate database constraints.
- Verify entity audit timestamps.
- Test service operations with real repository persistence.
- Validate service exception handling.
- Verify custom Micrometer metrics.
- Understand the role of test configuration.

## 3. Test Architecture

The repository and service integration tests use the following components:

| Component | Responsibility |
|---|---|
| JUnit 5 | Executes test cases |
| Spring Data JPA Test | Configures JPA testing infrastructure |
| Testcontainers | Starts PostgreSQL |
| PostgreSQL 16 | Provides the integration test database |
| CustomerRepository | Performs database operations |
| CustomerService | Implements customer business operations |
| SimpleMeterRegistry | Provides a test metrics registry |

## 4. PostgreSQL Test Configuration

The shared configuration is located at:

`src/test/java/com/company/insurance/config/TestcontainersConfiguration.java`

It defines a PostgreSQL container using:

- Image: `postgres:16-alpine`
- Database: `insurance_test_db`
- Username: `test_user`
- Password: `test_password`

The configuration uses `@ServiceConnection` to allow Spring Boot to derive the datasource connection details from the container.

Repository and service integration tests import this configuration using `@Import`.

## 5. Repository Integration Testing

### 5.1 Test Class

The repository integration test is:

`src/test/java/com/company/insurance/integration/CustomerRepositoryIntegrationTest.java`

It uses:

- `@DataJpaTest`
- `@AutoConfigureTestDatabase(replace = NONE)`
- `@Import(TestcontainersConfiguration.class)`

The `@DataJpaTest` annotation loads the JPA testing infrastructure.

The database replacement setting prevents Spring Boot from replacing the configured PostgreSQL database with an embedded database.

The test imports the shared Testcontainers configuration to connect to PostgreSQL.

### 5.2 Repository Test Scenarios

The integration test validates seven scenarios.

| No. | Test scenario | Expected behavior |
|---|---|---|
| 1 | Save and retrieve customer | Customer is persisted and retrieved |
| 2 | Find customer by ID | Correct customer is returned |
| 3 | Retrieve all customers | Saved customers are returned |
| 4 | Delete customer | Deleted customer is no longer available |
| 5 | Duplicate email | Database unique constraint rejects duplicate |
| 6 | Audit timestamps on creation | Creation and modification timestamps are populated |
| 7 | Update timestamp | Modification timestamp changes when the entity is updated |

### 5.3 Database Constraint Testing

The duplicate email test verifies the database's unique email constraint.

This is important because application-level validation alone cannot guarantee uniqueness when multiple requests execute concurrently.

The database remains responsible for enforcing the unique constraint.

The test validates that PostgreSQL rejects duplicate email values.

### 5.4 Entity Audit Testing

The repository tests also verify entity lifecycle behavior.

The creation test validates that audit timestamps are populated when a customer is persisted.

The update test verifies that the modification timestamp changes when an existing customer is updated.

These tests help validate JPA lifecycle callbacks and persistence behavior.

## 6. Service Integration Testing

### 6.1 Test Class

The service integration test is:

`src/test/java/com/company/insurance/integration/CustomerServiceIntegrationTest.java`

It uses:

- `@DataJpaTest`
- `@AutoConfigureTestDatabase(replace = NONE)`
- `@Import`

The imported components include:

- `CustomerService`
- `TestcontainersConfiguration`
- `MetricsTestConfiguration`

The actual CustomerService implementation is used rather than replacing it with a Mockito mock.

### 6.2 Metrics Test Configuration

CustomerService depends on Micrometer's `MeterRegistry`.

The JPA test slice does not automatically provide the required metrics registry in this test configuration.

A dedicated test configuration is therefore provided:

`src/test/java/com/company/insurance/config/MetricsTestConfiguration.java`

It registers a `SimpleMeterRegistry` bean.

This supplies the service with a lightweight in-memory metrics registry during testing.

The test configuration avoids introducing a dependency on an external monitoring system.

### 6.3 Service Test Scenarios

The service integration test validates six scenarios.

| No. | Test scenario | Expected behavior |
|---|---|---|
| 1 | Create customer | Customer is saved successfully |
| 2 | Verify generated ID and audit timestamps | Persisted customer contains generated and audit fields |
| 3 | Retrieve customer by ID | Correct customer response is returned |
| 4 | Retrieve missing customer | CustomerNotFoundException is raised |
| 5 | Retrieve all customers | Customer list is returned |
| 6 | Verify custom metric | Customer creation metric is incremented |

## 7. Custom Metrics Verification

CustomerService increments the following Micrometer metric when a customer is created:

`insurance.customers.created`

The service integration test verifies that the metric is incremented after successful customer creation.

The test uses `SimpleMeterRegistry` to inspect the metric value.

This validates both business behavior and the service's interaction with its metrics dependency.

## 8. Why Use Real PostgreSQL?

Using a real PostgreSQL container provides stronger database verification than relying exclusively on mocked repositories.

It helps validate:

- SQL execution.
- Hibernate persistence behavior.
- Database constraints.
- Transaction behavior.
- Entity mappings.
- Generated identifiers.
- Audit timestamps.

The integration tests therefore provide confidence that repository and service operations work with the actual database technology used by the application.

## 9. Running Repository Integration Tests

Execute only the repository integration test:

```powershell
mvn -Dtest=CustomerRepositoryIntegrationTest test
```

## 10. Running Service Integration Tests

Execute only the service integration test:

```powershell
mvn -Dtest=CustomerServiceIntegrationTest test
```

## 11. Running Both Integration Tests

Execute both test classes:

```powershell
mvn -Dtest=CustomerRepositoryIntegrationTest,CustomerServiceIntegrationTest test
```

Execute the complete test suite:

```powershell
mvn clean verify
```

Docker Desktop must be running before executing tests that require PostgreSQL Testcontainers.

## 12. Benefits

- Validates actual database persistence.
- Verifies PostgreSQL constraints.
- Tests entity lifecycle behavior.
- Validates service and repository interaction.
- Verifies exception handling.
- Tests custom metrics.
- Reduces dependence on mocked persistence behavior.
- Improves confidence in database-backed business operations.

## 13. Conclusion

Day 10 introduced repository and service integration tests using PostgreSQL Testcontainers.

The repository tests validate persistence operations, constraints, and entity timestamps.

The service tests validate customer operations, exception handling, and custom metrics using the actual service and repository components.

Together, these tests provide stronger confidence in the database and service layers of the Insurance Policy Management System.