# Day 11 – CI/CD Implementation Guide

## 1. Introduction

This document describes the complete Continuous Integration implementation for the Insurance Policy Management System.

The objective of Day 11 was to establish an automated build, testing, and code quality validation pipeline using GitHub Actions.

The implementation integrates:

- Git and GitHub.
- GitHub Actions.
- Java 21.
- Spring Boot.
- Maven Wrapper.
- JUnit 5 and Mockito.
- PostgreSQL Testcontainers.
- JaCoCo code coverage.
- Maven quality gates.

The pipeline validates application changes before they are merged into the `develop` branch.

## 2. Implementation Objectives

The main objectives were:

1. Automate application compilation.
2. Automate unit test execution.
3. Automate integration test execution.
4. Validate database interactions using PostgreSQL Testcontainers.
5. Generate code coverage reports.
6. Enforce a minimum line coverage of 90%.
7. Validate feature branch changes through GitHub Actions.
8. Validate Pull Requests targeting `develop`.
9. Establish a foundation for future release automation.

## 3. Technology Stack

| Component | Technology |
|---|---|
| Programming language | Java 21 |
| Application framework | Spring Boot 4.2.0 |
| Build tool | Maven Wrapper 3.10.2 |
| Source control | Git |
| Repository hosting | GitHub |
| CI automation | GitHub Actions |
| CI runner | Ubuntu |
| Automated testing | JUnit 5 |
| Mocking | Mockito |
| Integration testing | Spring Boot Test |
| Database testing | PostgreSQL 16 |
| Container framework | Testcontainers 2.0.5 |
| Code coverage | JaCoCo 0.8.13 |
| Container runtime | Docker |

## 4. Overall CI Architecture

The following diagram represents the Day 11 implementation.

```text id="cicdarch"
Developer
    |
    v
Feature Branch
    |
    v
Push to GitHub
    |
    v
GitHub Actions Workflow
    |
    v
Ubuntu Hosted Runner
    |
    v
Checkout Source Code
    |
    v
Configure Java 21
    |
    v
Maven clean verify
    |
    +-----------------------------+
    |                             |
    v                             v
Compile Application         Compile Tests
    |                             |
    +--------------+--------------+
                   |
                   v
             Execute Tests
                   |
          +--------+---------+
          |                  |
          v                  v
      Unit Tests       Integration Tests
                             |
                             v
                    Testcontainers
                             |
                             v
                      PostgreSQL 16
          |                  |
          +--------+---------+
                   |
                   v
              JaCoCo Report
                   |
                   v
           90% Coverage Check
                   |
          +--------+---------+
          |                  |
          v                  v
        Passed             Failed
          |                  |
          v                  v
     BUILD SUCCESS       BUILD FAILURE
          |
          v
      Pull Request
          |
          v
       Code Review
          |
          v
        Develop
```

## 5. GitHub Actions Workflow

The workflow file is located at:

`.github/workflows/ci.yml`

It supports the following triggers:

- Push to `feature/day-11-ci-cd`.
- Pull Request targeting `develop`.
- Manual execution using `workflow_dispatch`.

### Workflow implementation

```yaml id="workflow"
name: CI - Insurance Policy Management System

on:
  push:
    branches:
      - feature/day-11-ci-cd

  pull_request:
    branches:
      - develop

  workflow_dispatch:

permissions:
  contents: read

jobs:
  ci:
    name: Maven Build and Test - Java 21
    runs-on: ubuntu-latest

    steps:
      - name: Checkout source code
        uses: actions/checkout@v5

      - name: Set up Java 21
        uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: '21'
          cache: maven

      - name: Verify Java installation
        run: java -version

      - name: Verify Maven Wrapper
        run: ./mvnw --version

      - name: Clean and verify application
        run: ./mvnw -B -ntp clean verify
```

### Workflow execution

The workflow:

1. Checks out the source code.
2. Configures Java 21.
3. Verifies Java installation.
4. Verifies Maven Wrapper.
5. Executes the Maven verification lifecycle.
6. Reports success or failure to GitHub.

## 6. Maven Build and Verification

The CI workflow uses:

```bash id="verify"
./mvnw -B -ntp clean verify
```

This command executes the Maven build and verification lifecycle.

### Main phases

| Phase | Responsibility |
|---|---|
| clean | Removes previous build output |
| validate | Validates project configuration |
| compile | Compiles application code |
| test-compile | Compiles test source code |
| test | Executes automated tests |
| package | Packages the application |
| verify | Executes configured verification goals |

The Maven Wrapper ensures that the configured Maven version is used consistently across local and CI environments.

## 7. Automated Testing Integration

The project uses multiple testing strategies.

### Unit tests

JUnit 5 and Mockito are used to validate individual application components.

Examples:

- Service-layer business logic.
- Controller behavior.
- Exception handling.
- Validation logic.

### Integration tests

Integration tests validate interactions between application components and the database.

PostgreSQL Testcontainers is used to provide a real PostgreSQL database during testing.

### Test execution

Local Windows command:

```powershell id="localtest"
.\mvnw.cmd clean verify
```

GitHub Actions command:

```bash id="citest"
./mvnw -B -ntp clean verify
```

## 8. PostgreSQL Testcontainers Integration

Testcontainers starts an isolated PostgreSQL container for integration tests.

The project uses PostgreSQL 16 Alpine.

### Configuration

File:

`src/test/java/com/company/insurance/config/TestcontainersConfiguration.java`

```java id="tc"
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

### Test database schema initialization

File:

`src/test/resources/application.yaml`

```yaml id="testyaml"
spring:
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql
```

The schema is initialized using the existing database schema script.

The production application configuration is not changed to enable test database initialization.

Sample data is not loaded by this test-specific configuration.

### Benefits

- Real PostgreSQL database testing.
- Isolated test database.
- Repeatable test execution.
- No dependency on the developer's local database.
- Consistent database validation in CI.

## 9. JaCoCo Code Coverage Integration

JaCoCo is integrated through the Maven plugin.

Version:

`0.8.13`

The configuration includes three goals:

| Goal | Responsibility |
|---|---|
| prepare-agent | Attaches the JaCoCo Java agent |
| report | Generates coverage reports |
| check | Enforces coverage rules |

### Quality gate

The project enforces a minimum line coverage of 90%.

The relevant configuration is:

```xml id="qualitygate"
<rule>
    <element>BUNDLE</element>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
        </limit>
    </limits>
</rule>
```

### Report locations

Execution data:

```text id="exec"
target/jacoco.exec
```

HTML report:

```text id="html"
target/site/jacoco/index.html
```

XML report:

```text id="xml"
target/site/jacoco/jacoco.xml
```

### Quality gate behavior

| Coverage | Result |
|---|---|
| 95% | Pass |
| 90% | Pass |
| 89% | Fail |
| 75% | Fail |

The quality gate runs as part of the Maven verification lifecycle.

## 10. Git Branching Strategy

The project uses a feature-branch-based development strategy.

```text id="branches"
main
  |
  +---- develop
           |
           +---- feature/day-11-ci-cd
                       |
                       v
                 GitHub Actions
                       |
                       v
                 Pull Request
                       |
                       v
                    develop
```

### Feature implementation workflow

1. Checkout `develop`.
2. Pull the latest changes.
3. Create a feature branch.
4. Implement the CI/CD configuration.
5. Commit changes.
6. Push the feature branch.
7. Verify GitHub Actions.
8. Create a Pull Request.
9. Review the Pull Request checks.
10. Merge into `develop`.
11. Synchronize the local `develop` branch.
12. Delete the temporary feature branch.

### Documentation workflow

Documentation is maintained separately from feature implementation.

The documentation branch used for Day 11 is:

`docs/day-11-ci-cd-documentation`

The documentation changes are committed and merged through a separate Pull Request.

## 11. Git Commands Used

### Create feature branch

```powershell id="createfeature"
git checkout develop
git pull origin develop
git checkout -b feature/day-11-ci-cd
```

### Stage and commit

```powershell id="commit"
git add .
git diff --cached --check
git commit -m "ci: execute tests and coverage quality gate"
```

### Push feature branch

```powershell id="push"
git push -u origin feature/day-11-ci-cd
```

### Synchronize develop after merge

```powershell id="sync"
git checkout develop
git pull origin develop
```

### Delete merged feature branch

```powershell id="delete"
git branch -d feature/day-11-ci-cd
git push origin --delete feature/day-11-ci-cd
git fetch --prune
```

## 12. Actual Implementation Commits

The Day 11 feature implementation was committed through the following commits:

| Commit | Description |
|---|---|
| `05b2164` | Initial GitHub Actions workflow |
| `ad93467` | Mark Maven Wrapper as executable |
| `10131c7` | Add Maven CI pipeline |
| `d85b257` | Configure Testcontainers and JaCoCo quality gate |
| `160cc21` | Execute tests and coverage quality gate |

These changes were merged through Pull Request #13 into `develop`.

Merge commit:

`8913f97`

## 13. Validation Results

### Local validation

The local integration testing execution confirmed:

| Metric | Result |
|---|---:|
| Tests executed | 122 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Maven result | BUILD SUCCESS |

### GitHub Actions validation

The hosted GitHub Actions runner successfully:

- Checked out the repository.
- Configured Java 21.
- Executed Maven clean verification.
- Started PostgreSQL through Testcontainers.
- Executed automated tests.
- Generated JaCoCo coverage information.
- Evaluated the coverage quality gate.

The final workflow log confirmed:

```text id="success"
[INFO] Analyzed bundle 'insurance-policy-service' with 28 classes
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

The final Maven execution time was approximately 47 seconds.

### Pull Request validation

Pull Request #13 successfully passed its GitHub Actions checks and was merged into `develop`.

The feature branch was subsequently deleted locally and remotely.

## 14. Troubleshooting Guide

### Maven Wrapper permission issue

Error:

```text id="permission"
./mvnw: Permission denied
```

Resolution:

```powershell id="fixpermission"
git update-index --chmod=+x mvnw
```

### Docker unavailable

Error:

```text id="docker"
Could not find a valid Docker environment
```

Resolution:

1. Start Docker Desktop.
2. Verify Docker Engine availability.
3. Execute `docker version`.
4. Execute `docker ps`.

### PostgreSQL relation does not exist

Error:

```text id="relation"
relation "customers" does not exist
```

Resolution:

1. Verify Testcontainers configuration.
2. Verify the test-specific application configuration.
3. Verify the schema script location.
4. Verify that the test context imports the Testcontainers configuration.

### JaCoCo quality gate failure

Possible cause:

Measured line coverage is below 90%.

Resolution:

1. Open the HTML report.
2. Identify missed lines and methods.
3. Add meaningful test cases.
4. Execute `clean verify` again.

### GitHub Actions failure

Resolution:

1. Open the Actions tab.
2. Select the failed workflow run.
3. Inspect the failed job.
4. Identify the first meaningful error.
5. Fix the underlying issue.
6. Push the correction.
7. Verify the new workflow execution.

## 15. Security Considerations

The implementation follows these practices:

- GitHub Actions permissions are restricted to `contents: read`.
- No production credentials are stored in workflow YAML.
- Test database credentials are test-only values.
- GitHub Actions uses maintained checkout and Java setup actions.
- Feature changes are validated through Pull Requests.
- Production deployment is not included in the current workflow.

Future deployment automation should use GitHub Secrets or an appropriate external secrets-management solution for sensitive credentials.

## 16. Future Enhancements

The current implementation establishes Continuous Integration.

The following capabilities can be considered in future development.

### 16.1 Artifact Publishing

- Publish validated JAR artifacts.
- Maintain build version information.
- Store build artifacts for later deployment.
- Introduce release tagging.

### 16.2 Continuous Delivery

- Deploy automatically to a development environment.
- Introduce environment-specific configuration.
- Add deployment approval workflows.
- Validate deployed application health.

### 16.3 Continuous Deployment

- Automate production deployment.
- Introduce rollback mechanisms.
- Add deployment monitoring.
- Implement release strategies such as rolling or blue-green deployment.

### 16.4 Advanced Quality Gates

- Static code analysis.
- Dependency vulnerability scanning.
- Security checks.
- SonarQube integration.
- Additional test coverage rules.

### 16.5 Infrastructure Automation

- Docker image creation.
- Container registry integration.
- Kubernetes deployment.
- Infrastructure as Code.

These are future enhancements and are not part of the completed Day 11 implementation.

## 17. Day 11 Completion Summary

The Day 11 implementation established an automated CI pipeline for the Insurance Policy Management System.

The completed capabilities include:

- GitHub Actions workflow.
- Java 21 environment configuration.
- Maven build automation.
- Automated unit testing.
- PostgreSQL Testcontainers integration.
- JaCoCo coverage reporting.
- 90% minimum line coverage quality gate.
- Pull Request validation.
- Feature branch merge and cleanup.

The feature implementation was merged into `develop` through Pull Request #13.

The CI workflow successfully completed with:

`BUILD SUCCESS`

## 18. Conclusion

The Day 11 CI/CD implementation establishes an important foundation for production-oriented software engineering.

Automated compilation, testing, integration validation, and code coverage enforcement reduce manual effort and provide faster feedback to developers.

The architecture is designed to evolve into a complete software delivery pipeline with artifact publishing, release management, environment-specific deployments, and production automation in future assignments.