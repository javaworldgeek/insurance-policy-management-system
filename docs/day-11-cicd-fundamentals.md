# Day 11 – CI/CD Fundamentals

## 1. Introduction

Continuous Integration and Continuous Delivery (CI/CD) are software engineering practices that automate the process of building, testing, validating, and preparing applications for release.

The objective of this assignment is to understand CI/CD concepts and implement an automated Continuous Integration pipeline for the Insurance Policy Management System using GitHub Actions and Maven.

This implementation establishes a foundation for reliable, repeatable, and automated software validation.

## 2. Continuous Integration (CI)

Continuous Integration is the practice of frequently integrating code changes into a shared repository and automatically validating those changes.

Whenever a developer pushes code or raises a Pull Request, the CI pipeline can automatically execute a predefined sequence of activities.

### Typical CI activities

1. Check out the source code.
2. Configure the required Java environment.
3. Resolve Maven dependencies.
4. Compile application source code.
5. Compile test source code.
6. Execute automated tests.
7. Generate code coverage reports.
8. Enforce configured quality gates.
9. Package the application.

### Benefits

- Detects integration problems early.
- Reduces manual build and testing effort.
- Provides consistent build environments.
- Improves software quality.
- Gives developers faster feedback.
- Reduces the risk of introducing defects into shared branches.

## 3. Continuous Delivery

Continuous Delivery extends Continuous Integration by ensuring that successfully validated application changes remain ready for release.

The application can be built, tested, packaged, and prepared for deployment whenever required.

A production deployment may still require manual approval.

### Benefits

- Keeps the application release-ready.
- Reduces release preparation effort.
- Makes releases more predictable.
- Supports controlled deployments.
- Reduces deployment-related risks.

## 4. Continuous Deployment

Continuous Deployment takes automation further.

Every change that successfully passes the required pipeline validations is automatically deployed to the target environment.

Unlike Continuous Delivery, production deployment does not require a separate manual approval step.

## 5. CI vs Continuous Delivery vs Continuous Deployment

| Practice | Main responsibility | Production deployment |
|---|---|---|
| Continuous Integration | Build and validate changes | Not included |
| Continuous Delivery | Keep changes release-ready | May require approval |
| Continuous Deployment | Automatically release validated changes | Automated |

## 6. CI/CD Pipeline Architecture

The following architecture represents the validation process implemented in this project.

```text
Developer
    |
    v
Git feature branch
    |
    v
Push code to GitHub
    |
    v
GitHub Actions workflow
    |
    v
Checkout source code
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
Compile application         Compile tests
    |                             |
    +--------------+--------------+
                   |
                   v
          Execute automated tests
                   |
          +--------+---------+
          |                  |
          v                  v
      Unit tests       Integration tests
                             |
                             v
                 PostgreSQL Testcontainers
          |                  |
          +--------+---------+
                   |
                   v
              JaCoCo report
                   |
                   v
          90% line coverage gate
                   |
          +--------+---------+
          |                  |
          v                  v
       Passed              Failed
          |                  |
          v                  v
     BUILD SUCCESS      BUILD FAILURE
          |
          v
    Pull Request validation
          |
          v
     Merge into develop
```

## 7. GitHub Actions

GitHub Actions is the automation platform used to execute CI/CD workflows directly from a GitHub repository.

It supports automation triggered by repository events such as:

- Pushes to branches.
- Pull Requests.
- Manual workflow execution.
- Scheduled events.

### Important GitHub Actions concepts

| Concept | Description |
|---|---|
| Workflow | An automated process defined in a YAML file |
| Event | An activity that triggers a workflow |
| Runner | The machine that executes the workflow |
| Job | A collection of steps executed on a runner |
| Step | An individual task within a job |
| Action | A reusable unit of automation |

### GitHub-hosted runners

A runner is the environment in which GitHub Actions executes workflow jobs.

This project uses a GitHub-hosted Ubuntu runner.

The runner provides the environment needed to:

- Check out the repository.
- Configure Java.
- Execute Maven commands.
- Run automated tests.
- Start Docker containers for Testcontainers.
- Generate coverage reports.

## 8. Maven's Role in CI/CD

Maven manages project dependencies, compilation, testing, packaging, and build lifecycle execution.

This project uses the Maven Wrapper so that local and CI environments use the Maven version defined by the project.

### Important Maven commands

**Display Maven version**

```powershell
.\mvnw.cmd --version
```

**Clean and compile**

```powershell
.\mvnw.cmd clean compile
```

**Execute automated tests**

```powershell
.\mvnw.cmd test
```

**Package the application**

```powershell
.\mvnw.cmd package
```

**Execute the complete verification lifecycle**

```powershell
.\mvnw.cmd clean verify
```

The `verify` lifecycle executes the configured validation goals, including the JaCoCo report and coverage quality gate.

## 9. CI/CD Implementation Technology Stack

The Insurance Policy Management System uses the following components:

| Component | Technology |
|---|---|
| Source control | Git |
| Repository hosting | GitHub |
| CI automation | GitHub Actions |
| Programming language | Java 21 |
| Application framework | Spring Boot 4.2.0 |
| Build tool | Maven Wrapper |
| Automated testing | JUnit 5 and Mockito |
| Integration testing | Testcontainers |
| Integration test database | PostgreSQL 16 |
| Code coverage | JaCoCo 0.8.13 |
| CI runner | GitHub-hosted Ubuntu runner |
| Container runtime | Docker |

## 10. Branching and CI Validation Strategy

The project follows a feature-branch-based development workflow.

```text
main
  |
  +---- develop
           |
           +---- feature/day-11-ci-cd
                       |
                       v
                GitHub Actions CI
                       |
                       v
                 Pull Request
                       |
                       v
                    develop
```

### Workflow triggers

The Day 11 GitHub Actions workflow supports:

- Pushes to `feature/day-11-ci-cd`.
- Pull Requests targeting `develop`.
- Manual execution through `workflow_dispatch`.

### Development process

1. Create a feature branch from `develop`.
2. Implement the required changes.
3. Push the feature branch to GitHub.
4. Allow GitHub Actions to execute the CI workflow.
5. Raise a Pull Request targeting `develop`.
6. Verify the Pull Request checks.
7. Review the changes.
8. Merge only after successful validation.

This approach keeps the `main` and `develop` branches protected from unvalidated direct changes through the team's review process.

## 11. Quality and Security Principles

The following principles are applied to the CI pipeline:

1. Automate repeatable build and testing activities.
2. Keep the build process consistent across environments.
3. Use the Maven Wrapper.
4. Execute automated tests before accepting changes.
5. Enforce minimum code coverage.
6. Use minimal GitHub Actions permissions.
7. Avoid committing passwords, tokens, and other secrets.
8. Validate changes through Pull Requests.
9. Keep production deployment separate from CI validation until a deployment pipeline is introduced.

## 12. Current Implementation Scope

The Day 11 implementation establishes Continuous Integration and release-readiness validation.

### Implemented capabilities

- GitHub Actions workflow.
- Java 21 environment setup.
- Maven build and packaging.
- Automated unit and integration tests.
- PostgreSQL Testcontainers integration.
- JaCoCo coverage reporting.
- 90% minimum line coverage quality gate.
- Pull Request validation.

### Not included

Automatic deployment to development, staging, or production environments is not included in this implementation.

Continuous Delivery and Continuous Deployment can be introduced in future assignments.

## 13. Conclusion

CI/CD improves software delivery by automating repetitive engineering activities and providing rapid feedback.

In this project, GitHub Actions, Maven, JUnit, Testcontainers, and JaCoCo work together to validate application changes before they are merged into the development branch.

This foundation can later be extended with artifact publishing, release automation, environment-specific deployments, approval workflows, and production deployment pipelines.