# Day 11 – Maven Build and Automated Testing

## 1. Introduction

Maven is the build automation and dependency management tool used by the Insurance Policy Management System.

As part of the Day 11 CI/CD implementation, Maven is integrated with GitHub Actions to automate:

- Source code compilation.
- Test source compilation.
- Unit test execution.
- Integration test execution.
- Application packaging.
- Code coverage reporting.
- Code coverage quality validation.

The objective is to ensure that every proposed code change is validated consistently before it is merged into the `develop` branch.

## 2. Project Build Environment

The project uses the following build and testing technologies.

| Component | Version / Technology |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Maven Wrapper | 3.10.2 |
| System Maven | 3.9.9 |
| JUnit | JUnit 5 |
| Mocking framework | Mockito |
| Integration testing | Spring Boot Test |
| Test database | PostgreSQL 16 |
| Container framework | Testcontainers 2.0.5 |
| Code coverage | JaCoCo 0.8.13 |

The Maven Wrapper is used in both local development and GitHub Actions.

## 3. Maven Wrapper

The Maven Wrapper allows developers to execute Maven without requiring a separately installed Maven distribution.

It ensures that the project uses the configured Maven version consistently.

### Project files

```text
insurance-policy-service/
    .mvn/
        wrapper/
            maven-wrapper.properties
    mvnw
    mvnw.cmd
    pom.xml
```

### Windows PowerShell commands

Display Maven version:

```powershell
.\mvnw.cmd --version
```

Clean and compile:

```powershell
.\mvnw.cmd clean compile
```

Execute tests:

```powershell
.\mvnw.cmd test
```

Execute complete verification:

```powershell
.\mvnw.cmd clean verify
```

### Linux commands

GitHub Actions uses an Ubuntu runner.

```bash
./mvnw --version
./mvnw clean compile
./mvnw test
./mvnw clean verify
```

### Executable permission

The Maven Wrapper script must have executable permission on Linux.

The Git executable permission was updated using:

```powershell
git update-index --chmod=+x mvnw
```

The resulting Git file mode is:

```text
100755
```

This allows GitHub Actions to execute `./mvnw`.

## 4. Maven Build Lifecycle

Maven provides a predefined build lifecycle consisting of phases.

Important phases include:

| Phase | Responsibility |
|---|---|
| validate | Validate project configuration |
| compile | Compile application source code |
| test | Execute unit and integration tests configured for the test phase |
| package | Create the application artifact |
| verify | Execute additional verification and quality checks |
| install | Install the artifact into the local Maven repository |
| deploy | Publish the artifact to a remote repository |

Maven executes the preceding phases when a later lifecycle phase is requested.

For example:

```powershell
.\mvnw.cmd clean verify
```

This executes the clean lifecycle and then the default lifecycle through the verify phase.

### Important distinction

The `test` phase executes tests, but it does not execute every later verification goal.

The `verify` phase is used in this project because JaCoCo reporting and coverage validation are configured during verification.

## 5. Maven Build Commands Used in This Project

### 5.1 Clean

```powershell
.\mvnw.cmd clean
```

Removes the previous build output, normally under the `target` directory.

### 5.2 Compile

```powershell
.\mvnw.cmd compile
```

Compiles the application source code.

### 5.3 Test

```powershell
.\mvnw.cmd test
```

Compiles test sources and executes the configured automated tests.

### 5.4 Package

```powershell
.\mvnw.cmd package
```

Packages the application into its configured artifact.

### 5.5 Verify

```powershell
.\mvnw.cmd clean verify
```

Executes the complete build and verification process, including automated tests, JaCoCo reporting, and the configured coverage quality gate.

### 5.6 CI execution command

The GitHub Actions workflow uses:

```bash
./mvnw -B -ntp clean verify
```

| Option | Description |
|---|---|
| `-B` | Runs Maven in batch mode |
| `-ntp` | Disables transfer progress output |
| `clean` | Removes previous build output |
| `verify` | Runs the configured verification lifecycle |

## 6. Automated Testing Strategy

The project uses multiple testing approaches.

### 6.1 Unit Testing

Unit tests validate individual components independently.

Examples include:

- Service-layer business logic.
- Validation logic.
- Exception handling.
- Utility methods.

Technologies:

- JUnit 5.
- Mockito.

Mockito is used to mock dependencies and isolate the component being tested.

### 6.2 Controller Testing

Controller tests validate HTTP request handling and response behavior.

They can verify:

- HTTP status codes.
- Request validation.
- Response payloads.
- Exception handling.
- Service interaction.

Spring Boot testing support and MockMvc are used where appropriate.

### 6.3 Repository Testing

Repository tests validate database interactions.

They verify:

- Entity persistence.
- Query execution.
- Data retrieval.
- Constraint enforcement.
- Database integration behavior.

### 6.4 Integration Testing

Integration tests validate interactions between multiple application components.

In this project, PostgreSQL Testcontainers provides a real PostgreSQL database for integration testing.

This helps identify database-related problems that may not be detected by tests using mocks alone.

## 7. Testcontainers Architecture

Testcontainers is a Java library that allows automated tests to start and manage disposable Docker containers.

The Insurance Policy Management System uses PostgreSQL 16 for integration testing.

### Architecture

```text
GitHub Actions Runner
        |
        v
    Maven Verify
        |
        v
    JUnit 5 Tests
        |
        v
  Testcontainers
        |
        v
  Docker Engine
        |
        v
 PostgreSQL 16 Container
        |
        v
 Spring Boot Application
        |
        v
 DataSource / HikariCP
        |
        v
 Hibernate / JPA
        |
        v
 PostgreSQL Database
```

### Benefits

- Uses a real PostgreSQL database.
- Avoids dependency on a developer's local database.
- Provides isolated test databases.
- Supports repeatable integration tests.
- Reduces differences between local and CI environments.

## 8. Testcontainers Configuration

The project contains the following test configuration.

File:

`src/test/java/com/company/insurance/config/TestcontainersConfiguration.java`

```java
package com.company.insurance.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {

        return new PostgreSQLContainer("postgres:16-alpine")
                .withDatabaseName("insurance_test_db")
                .withUsername("test_user")
                .withPassword("test_password");
    }
}
```

### Configuration explanation

**@TestConfiguration**

Defines additional Spring configuration specifically for tests.

**@Bean**

Registers the PostgreSQL container as a Spring-managed bean.

**@ServiceConnection**

Allows Spring Boot to derive the required database connection details from the container.

**PostgreSQLContainer**

Defines the PostgreSQL Docker container used during integration testing.

The database name, username, and password are test-only values.

## 9. Importing Testcontainers Configuration

The Testcontainers configuration must be imported into the relevant Spring test contexts.

The following test classes use the configuration:

- `InsurancePolicyServiceApplicationTests`
- `HealthControllerTest`
- `CustomerRepositoryTest`

The test classes use:

```java
@Import(TestcontainersConfiguration.class)
```

This allows Spring Boot to initialize the PostgreSQL container for those test contexts.

## 10. Test-Specific Application Configuration

The production application configuration must remain separate from test database initialization.

The project uses:

`src/test/resources/application.yaml`

```yaml
# ==========================================
# TEST DATABASE INITIALIZATION
# ==========================================

spring:
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql
```

### Explanation

**spring.sql.init.mode: always**

Enables SQL initialization for test contexts.

**schema-locations**

Specifies the schema script used to create the required database tables.

The test database uses:

`src/main/resources/db/schema.sql`

The sample data script is not loaded by this test configuration.

### Production and test separation

Production configuration remains in:

`src/main/resources/application.yaml`

Test-specific configuration is stored in:

`src/test/resources/application.yaml`

This separation avoids changing production database initialization behavior merely to support automated tests.

The production JPA configuration continues to use:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: none
```

The schema is initialized explicitly for the test environment.

## 11. Test Database Initialization Flow

The integration testing process follows this sequence:

1. JUnit starts the Spring test context.
2. Testcontainers starts a PostgreSQL 16 container.
3. Spring Boot discovers the container connection details.
4. HikariCP establishes the database connection.
5. Spring SQL initialization executes `db/schema.sql`.
6. Hibernate initializes the JPA infrastructure.
7. Integration tests execute against PostgreSQL.
8. Testcontainers manages the container lifecycle.

The test database is isolated from the developer's local application database.

## 12. CI Execution of Automated Tests

The GitHub Actions workflow executes:

```bash
./mvnw -B -ntp clean verify
```

This command performs the configured Maven verification lifecycle.

The CI runner provides Docker support required by Testcontainers.

The workflow validates:

- Application compilation.
- Test compilation.
- Unit test execution.
- Spring Boot integration tests.
- PostgreSQL Testcontainers integration.
- JaCoCo report generation.
- Coverage quality gate.

A failed test causes Maven verification to fail and the GitHub Actions job to report failure.

## 13. Local Test Execution Commands

Developers can execute tests locally before pushing changes.

### Run all tests

```powershell
.\mvnw.cmd test
```

### Run one test class

```powershell
.\mvnw.cmd -Dtest=CustomerRepositoryTest test
```

### Run the complete verification lifecycle

```powershell
.\mvnw.cmd clean verify
```

### Run a clean build without executing tests

```powershell
.\mvnw.cmd clean package -DskipTests
```

The last command is useful for build and packaging checks, but it is not a substitute for the full CI verification process.

## 14. Troubleshooting

### Issue 1 – Docker engine unavailable

Possible error:

```text
Could not find a valid Docker environment
```

Cause:

Docker Desktop may not be running or its Linux container engine may be unavailable.

Resolution:

1. Start Docker Desktop.
2. Confirm the Docker engine is running.
3. Execute:

```powershell
docker version
docker ps
```

### Issue 2 – PostgreSQL container startup failure

Possible causes:

- Docker resource constraints.
- Image download failure.
- Docker daemon unavailable.
- Container startup timeout.

Resolution:

Review the Testcontainers logs and confirm Docker is operational.

### Issue 3 – Database relation does not exist

Possible error:

```text
relation "customers" does not exist
```

Possible cause:

The test database schema was not initialized before repository tests executed.

Resolution:

Verify:

- Test-specific `application.yaml` exists.
- The schema location is correct.
- The schema file is available on the test classpath.
- Testcontainers configuration is imported.

### Issue 4 – Unable to determine Hibernate dialect

Possible cause:

The test datasource was not configured or connected correctly.

Resolution:

Verify the Testcontainers configuration and Spring Boot service connection setup.

### Issue 5 – Database authentication failure

Possible causes:

- Incorrect test database credentials.
- Container configuration mismatch.
- Incorrect datasource configuration.

Resolution:

Verify the PostgreSQL container configuration and the connection details provided to Spring Boot.

### Issue 6 – Unique constraint violations

Some tests intentionally attempt duplicate records to validate database constraints.

Such SQL warnings are expected when the test asserts the corresponding failure behavior.

They should not be treated as test failures when the test itself passes.

## 15. Day 11 Validation Results

The local integration testing and GitHub Actions CI pipeline were successfully validated.

The local test execution confirmed:

| Metric | Result |
|---|---:|
| Tests executed | 122 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build result | BUILD SUCCESS |

The GitHub Actions workflow also successfully:

- Configured Java 21.
- Executed the Maven verification lifecycle.
- Started PostgreSQL through Testcontainers.
- Executed automated tests.
- Generated JaCoCo coverage information.
- Passed the configured coverage quality gate.

The final CI log confirmed:

```text
All coverage checks have been met.

BUILD SUCCESS
```

## 16. Best Practices

1. Use the Maven Wrapper for consistent builds.
2. Keep test configuration separate from production configuration.
3. Use Testcontainers when database compatibility matters.
4. Prefer meaningful assertions over tests that only execute code.
5. Keep unit tests independent of external infrastructure.
6. Use integration tests to validate important component interactions.
7. Avoid committing credentials or sensitive configuration.
8. Execute `clean verify` before raising a Pull Request.
9. Review CI logs when a workflow fails.
10. Keep database schema initialization repeatable.

## 17. Conclusion

Maven, JUnit 5, Mockito, Spring Boot testing support, and Testcontainers provide the foundation for automated application validation.

The Day 11 implementation integrates these technologies into GitHub Actions so that application changes are compiled, tested, and verified consistently.

Using a real PostgreSQL container improves integration test reliability and helps identify database-related issues before code reaches the shared development branch.