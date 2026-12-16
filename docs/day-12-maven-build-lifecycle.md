# Day 12 - Maven Build Lifecycle and Dependency Management

## 1. Overview

This document explains the Maven build lifecycle used in the Insurance Policy Management System.

The objective is to understand how Maven manages dependencies, compiles source code, executes automated tests, packages the application and validates build quality.

## 2. Project Technology Stack

| Component | Technology |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Maven | 3.10.2 |
| Maven Wrapper | 3.3.4 |
| Database | PostgreSQL 16 |
| Testing | JUnit Jupiter, Mockito |
| Integration Testing | Testcontainers 2.0.5 |
| Code Coverage | JaCoCo 0.8.13 |
| Build Artifact | Executable Spring Boot JAR |

## 3. Maven Project Configuration

The project uses the Spring Boot parent POM.

Important configuration:

- Group ID: `com.company`
- Artifact ID: `insurance-policy-service`
- Project Version: `0.1.0-SNAPSHOT`
- Java Version: `21`

The Maven project configuration is maintained in `pom.xml`.

### 3.1 Dependency Management

Dependencies are classified by their scope.

| Scope | Purpose |
|---|---|
| compile | Available during compilation and runtime |
| runtime | Required when executing the application |
| test | Required only during testing |
| provided | Supplied by the runtime environment |

Examples from this project:

- Spring Boot starters: application framework dependencies.
- PostgreSQL driver: database connectivity.
- JUnit Jupiter: automated testing.
- Mockito: mocking dependencies in unit tests.
- Testcontainers: integration testing with containerized PostgreSQL.

### 3.2 Direct and Transitive Dependencies

Direct dependencies are explicitly declared in `pom.xml`.

Transitive dependencies are automatically included because they are required by other dependencies.

Maven resolves these dependencies and constructs the project classpath.

Command:

```powershell
.\mvnw.cmd dependency:tree
```

## 4. Maven Build Lifecycle

Maven provides predefined build lifecycles consisting of ordered phases.

Important phases include:

| Phase | Responsibility |
|---|---|
| validate | Validate project configuration |
| compile | Compile application source code |
| test | Execute unit tests |
| package | Generate the application package |
| verify | Perform additional quality and verification checks |
| install | Install the artifact into the local Maven repository |
| deploy | Publish the artifact to a remote Maven repository |

Executing a later phase automatically executes the earlier phases in that lifecycle.

For example, executing `verify` runs the earlier phases, including compilation, testing and packaging.

## 5. Maven Commands Used in the Project

### 5.1 Clean

```powershell
.\mvnw.cmd clean
```

Removes the previous build output from the `target` directory.

### 5.2 Compile

```powershell
.\mvnw.cmd compile
```

Compiles application source code.

### 5.3 Test

```powershell
.\mvnw.cmd test
```

Executes automated tests.

### 5.4 Package

```powershell
.\mvnw.cmd package
```

Packages the application into a JAR.

### 5.5 Verify

```powershell
.\mvnw.cmd verify
```

Executes the complete lifecycle up to the verification phase.

This project uses JaCoCo to enforce a minimum 90% line coverage requirement during verification.

### 5.6 Install

```powershell
.\mvnw.cmd install
```

Installs the generated artifact into the local Maven repository.

### 5.7 Full CI Build

```powershell
.\mvnw.cmd -B -ntp clean verify
```

This is the command used by the GitHub Actions CI workflow.

- `-B`: Batch mode.
- `-ntp`: Suppresses Maven transfer progress output.
- `clean`: Removes previous build output.
- `verify`: Executes the build and verification lifecycle.

## 6. Spring Boot Maven Plugin

The project uses the Spring Boot Maven Plugin to generate an executable JAR.

The plugin performs the repackage operation.

The resulting JAR contains:

- Application classes.
- Application resources.
- Required runtime dependencies.
- Spring Boot launcher.

The generated artifact can be executed independently using Java.

Example:

```powershell
java -jar target\insurance-policy-service-0.1.0-SNAPSHOT.jar
```

## 7. JaCoCo Code Coverage

JaCoCo measures automated test coverage.

The project uses JaCoCo version 0.8.13.

Important executions:

- `prepare-agent`: Configures the coverage agent.
- `report`: Generates the coverage report.
- `check`: Enforces the configured coverage threshold.

The project enforces a minimum line coverage of 90%.

Coverage verification is integrated into the Maven `verify` phase.

## 8. Maven Wrapper

The project uses Maven Wrapper to ensure a consistent Maven distribution across developer machines and CI environments.

Configuration file:

```text
.mvn/wrapper/maven-wrapper.properties
```

The configured distribution is Maven 3.10.2.

Wrapper configuration:

- Wrapper version: 3.3.4
- Distribution type: only-script
- Distribution URL: Apache Maven 3.10.2 binary ZIP

Useful commands:

```powershell
.\mvnw.cmd --version
.\mvnw.cmd clean verify
```

The wrapper downloads the configured Maven distribution when it is not already available locally.

## 9. Build Output Structure

Maven generates build output under:

```text
target/
```

Important outputs include:

- Compiled application classes.
- Compiled test classes.
- Test reports.
- JaCoCo coverage reports.
- Executable Spring Boot JAR.
- Original pre-repackaged JAR.

The executable JAR is the artifact used by the CI pipeline.

## 10. Build Quality and CI Integration

The GitHub Actions workflow executes:

```bash
./mvnw -B -ntp clean verify
```

The pipeline performs:

1. Java environment setup.
2. Maven Wrapper verification.
3. Source compilation.
4. Automated test execution.
5. Executable JAR generation.
6. JaCoCo coverage validation.
7. Build artifact upload.

The build must pass all configured quality checks before the artifact is uploaded.

## 11. Key Engineering Decisions

1. Maven Wrapper is used to standardize the build environment.
2. Java 21 is the application development baseline.
3. Maven `verify` is used as the CI quality gate.
4. JaCoCo enforces the minimum line coverage requirement.
5. Spring Boot Maven Plugin generates an executable JAR.
6. Dependencies are managed centrally through Maven.
7. Build artifacts are generated before deployment.

## 12. Conclusion

The Maven build lifecycle provides a standardized and repeatable process for compiling, testing, packaging and validating the Insurance Policy Management System.

Integrating Maven verification into GitHub Actions ensures that application changes are tested and validated before build artifacts are promoted to deployment environments.
