# Day 11 – GitHub Actions Setup and Configuration

## 1. Introduction

GitHub Actions is an automation platform integrated into GitHub that allows developers to automate software development workflows.

It supports Continuous Integration and Continuous Delivery by executing predefined workflows in response to repository events.

In the Insurance Policy Management System, GitHub Actions is used to automate the Maven build, automated testing, integration testing, and code coverage validation.

## 2. GitHub Actions Architecture

The main components of GitHub Actions are:

| Component | Description |
|---|---|
| Workflow | An automated process defined using YAML |
| Event | An activity that triggers a workflow |
| Runner | The machine that executes the workflow |
| Job | A collection of steps executed on a runner |
| Step | An individual task within a job |
| Action | A reusable automation component |

### Execution architecture

```text
GitHub Repository
       |
       v
Repository Event
       |
       v
GitHub Actions Workflow
       |
       v
Job
       |
       v
GitHub-hosted Runner
       |
       +-----------------------+
       |                       |
       v                       v
Checkout Source          Configure Java
       |                       |
       +-----------+-----------+
                   |
                   v
             Execute Maven
                   |
                   v
          Build and Test Results
                   |
                   v
             CI Status
```

## 3. Workflow File Location

GitHub Actions workflow files must be stored in the following repository directory:

```text
.github/
    workflows/
        ci.yml
```

The `.github/workflows` directory is automatically recognized by GitHub.

Workflow definitions are written in YAML format.

The project workflow is:

`.github/workflows/ci.yml`

## 4. Workflow Triggers

A workflow can be triggered by different GitHub repository events.

The Day 11 workflow supports three triggers.

### 4.1 Push event

```yaml
on:
  push:
    branches:
      - feature/day-11-ci-cd
```

This trigger executes the workflow whenever code is pushed to the configured feature branch.

### 4.2 Pull Request event

```yaml
on:
  pull_request:
    branches:
      - develop
```

This trigger executes the workflow when a Pull Request targets the `develop` branch.

It helps validate proposed changes before merging them.

### 4.3 Manual execution

```yaml
on:
  workflow_dispatch:
```

This trigger allows an authorized user to start the workflow manually from the GitHub Actions interface.

## 5. Complete Workflow Configuration

The following is the Day 11 CI workflow implemented in the project.

File: `.github/workflows/ci.yml`

```yaml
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

## 6. Workflow Configuration Explained

### 6.1 Workflow name

```yaml
name: CI - Insurance Policy Management System
```

Defines the display name shown in the GitHub Actions interface.

### 6.2 Permissions

```yaml
permissions:
  contents: read
```

Restricts the workflow's repository permissions to read access for repository contents.

Using minimal permissions reduces unnecessary access.

### 6.3 Job definition

```yaml
jobs:
  ci:
    name: Maven Build and Test - Java 21
    runs-on: ubuntu-latest
```

Defines a job named `ci`.

The job executes on a GitHub-hosted Ubuntu runner.

### 6.4 Checkout action

```yaml
- name: Checkout source code
  uses: actions/checkout@v5
```

Checks out the repository source code into the runner workspace.

Without this step, the runner would not have the project files required for the build.

### 6.5 Java environment setup

```yaml
- name: Set up Java 21
  uses: actions/setup-java@v5
  with:
    distribution: temurin
    java-version: '21'
    cache: maven
```

Configures Java 21 using the Eclipse Temurin distribution.

The Maven cache option helps reuse downloaded dependencies between workflow runs when the cache is available.

### 6.6 Java verification

```yaml
- name: Verify Java installation
  run: java -version
```

Displays the installed Java version in the workflow logs.

### 6.7 Maven Wrapper verification

```yaml
- name: Verify Maven Wrapper
  run: ./mvnw --version
```

Displays the Maven Wrapper version used by the CI environment.

The Maven Wrapper provides a consistent Maven version without requiring a separately installed system Maven.

### 6.8 Build and verification

```yaml
- name: Clean and verify application
  run: ./mvnw -B -ntp clean verify
```

Executes the Maven verification lifecycle.

| Option | Purpose |
|---|---|
| `clean` | Removes previous build output |
| `verify` | Executes the configured verification lifecycle |
| `-B` | Enables batch mode |
| `-ntp` | Disables Maven transfer progress output |

The verification lifecycle includes compilation, automated tests, integration tests, JaCoCo report generation, and the configured coverage quality gate.

## 7. GitHub-hosted Runners

A GitHub-hosted runner is a virtual machine managed by GitHub that executes workflow jobs.

This project uses:

```yaml
runs-on: ubuntu-latest
```

The runner provides the environment needed to:

- Check out the repository.
- Install and configure Java.
- Execute Maven commands.
- Run JUnit and Mockito tests.
- Start Docker containers for Testcontainers.
- Connect to PostgreSQL containers.
- Generate JaCoCo reports.

Each hosted job receives a fresh runner environment.

## 8. Maven Wrapper in GitHub Actions

The project uses the Maven Wrapper rather than relying on a globally installed Maven version.

Local Windows command:

```powershell
.\mvnw.cmd --version
```

GitHub Actions Ubuntu command:

```bash
./mvnw --version
```

### Executable permission

On Linux, the Maven Wrapper script must have executable permission.

The repository permission was updated using:

```powershell
git update-index --chmod=+x mvnw
```

The resulting Git mode is:

```text
100755
```

This ensures that GitHub's Linux runner can execute `./mvnw`.

## 9. GitHub Actions Execution Flow

The workflow follows this sequence:

1. A developer pushes changes to the feature branch.
2. GitHub detects the push event.
3. GitHub Actions starts the CI workflow.
4. The runner checks out the source code.
5. Java 21 is configured.
6. Maven Wrapper is verified.
7. Maven executes `clean verify`.
8. Automated tests execute.
9. Testcontainers starts PostgreSQL for integration tests.
10. JaCoCo generates the coverage report.
11. The coverage quality gate is evaluated.
12. GitHub reports the final workflow status.

A Pull Request targeting `develop` triggers the same CI validation.

## 10. Viewing Workflow Results

Workflow execution results are available in the GitHub repository.

Navigation:

1. Open the GitHub repository.
2. Select the Actions tab.
3. Select the workflow named `CI - Insurance Policy Management System`.
4. Open the required workflow execution.
5. Review the job and individual step logs.

### Successful execution

A successful workflow displays a green check mark.

The Maven output includes:

```text
All coverage checks have been met.

BUILD SUCCESS
```

A failed workflow displays a failure status and provides logs for troubleshooting.

## 11. Troubleshooting

### Issue 1 – Maven Wrapper permission denied

Possible error:

```text
./mvnw: Permission denied
```

Cause:

The Maven Wrapper does not have executable permission in Git.

Resolution:

```powershell
git update-index --chmod=+x mvnw
git commit -m "build: mark Maven wrapper as executable"
git push
```

### Issue 2 – Java version mismatch

Cause:

The configured Java version does not match the project's requirements.

Resolution:

Verify the workflow configuration:

```yaml
distribution: temurin
java-version: '21'
```

### Issue 3 – Maven dependency resolution failure

Possible causes:

- Repository connectivity issues.
- Incorrect dependency coordinates.
- Repository availability issues.

Resolution:

Inspect the Maven error logs and verify the dependency configuration in `pom.xml`.

### Issue 4 – Testcontainers failure

Possible causes:

- Docker is unavailable.
- Container startup failure.
- PostgreSQL initialization failure.
- Test database configuration problems.

Resolution:

Review Docker and Testcontainers logs in the failed workflow.

### Issue 5 – JaCoCo quality gate failure

Possible cause:

The measured line coverage is below the configured minimum.

Resolution:

Inspect the JaCoCo report and improve meaningful automated test coverage.

## 12. Security Considerations

The workflow follows these security practices:

1. Use minimal repository permissions.
2. Avoid hardcoding credentials in YAML files.
3. Do not commit database passwords or access tokens.
4. Use GitHub Secrets when future deployment workflows require credentials.
5. Use trusted and maintained GitHub Actions.
6. Review workflow changes through Pull Requests.

## 13. Current Implementation Scope

The current workflow provides automated Continuous Integration.

Implemented features:

- Push-based CI execution.
- Pull Request validation.
- Manual workflow execution.
- Java 21 configuration.
- Maven Wrapper execution.
- Maven clean verification.
- Automated testing.
- Testcontainers integration.
- JaCoCo coverage reporting.
- Coverage quality gate.

Automatic deployment and environment promotion are not included.

## 14. Conclusion

GitHub Actions provides a convenient and scalable way to automate software validation directly from the repository.

The Day 11 implementation establishes an automated CI workflow that validates changes before they are merged into the `develop` branch.

The same foundation can later support artifact publishing, release automation, environment-specific deployments, and production deployment workflows.