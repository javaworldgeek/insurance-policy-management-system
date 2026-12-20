# Day 12 - Build Artifact Management

## 1. Overview

Build artifact management is the process of generating, storing, validating, transferring, and distributing application build outputs.

In the Insurance Policy Management System, Maven generates an executable Spring Boot JAR. GitHub Actions uploads this JAR as a workflow artifact, validates its availability, and makes it available to the DEV deployment simulation.

The objective is to build the application once and use the generated artifact across subsequent pipeline jobs instead of rebuilding it independently in each job.

## 2. Project Build Artifact

The project generates the following executable JAR:

```text
insurance-policy-service-0.1.0-SNAPSHOT.jar
```

The artifact is generated under:

```text
target/
```

The Maven build command used by the CI pipeline is:

```bash
./mvnw -B -ntp clean verify
```

This command executes the Maven lifecycle through the verify phase, including compilation, testing, packaging, and configured quality checks.

The Spring Boot Maven Plugin repackages the application into an executable JAR containing the application classes, Spring Boot launcher, and runtime dependencies.

## 3. Artifact Characteristics

| Attribute | Value |
|---|---|
| Artifact name | insurance-policy-service |
| Packaging | JAR |
| Version | 0.1.0-SNAPSHOT |
| Java version | 21 |
| Spring Boot version | 4.2.0 |
| Build tool | Maven 3.10.2 |
| Output directory | target/ |
| Artifact format | Executable Spring Boot JAR |

The JAR is self-contained with respect to its packaged application classes and runtime dependencies. External services such as PostgreSQL remain separate runtime requirements.

## 4. GitHub Actions Artifact Upload

The CI workflow uses:

```yaml
- name: Upload executable JAR
  uses: actions/upload-artifact@v4
  with:
    name: insurance-policy-service-jar
    path: target/insurance-policy-service-*.jar
    retention-days: 14
```

### Explanation

- `actions/upload-artifact@v4` uploads build output to GitHub Actions.
- `name` identifies the artifact within the workflow run.
- `path` selects the generated executable JAR.
- `retention-days` configures how long GitHub retains the artifact.

The wildcard allows the upload step to match the JAR when the Maven project version changes.

The artifact is associated with its workflow run. It is not automatically a permanent release distribution or a replacement for a package repository.

## 5. Artifact Validation

The pipeline includes a separate artifact validation job.

Its responsibilities are:

1. Download the uploaded artifact.
2. Confirm that the expected JAR exists.
3. Calculate and display its SHA-256 checksum.

The workflow uses:

```yaml
- name: Download build artifact
  uses: actions/download-artifact@v4
  with:
    name: insurance-policy-service-jar
    path: downloaded-artifact
```

The validation job checks that the downloaded JAR is available before proceeding.

### SHA-256 checksum

The pipeline calculates a checksum using:

```bash
sha256sum downloaded-artifact/*.jar
```

A checksum is a fingerprint of the file contents. It can help detect whether a file has changed during transfer.

For a meaningful integrity comparison, calculate the checksum of the same JAR at both the source and destination and compare the values.

A checksum by itself does not establish who produced the artifact or prove that the build is trustworthy.

## 6. Artifact Transfer Between Jobs

GitHub Actions jobs normally execute in separate runner environments.

Files created in one job are not automatically available in another job.

The workflow therefore uses artifact upload and download steps to transfer the JAR between jobs.

The current pipeline has three relevant jobs:

| Job | Responsibility |
|---|---|
| `ci` | Build, test, package, and upload the JAR |
| `artifact_validation` | Download and validate the JAR |
| `deploy_dev` | Download the same artifact and execute the DEV deployment simulation |

Job dependencies are configured using `needs`.

The deployment simulation depends on successful artifact validation.

## 7. Build Once, Deploy the Same Artifact

The pipeline follows the Build Once, Deploy the Same Artifact principle.

The intended flow is:

1. Build the application in the CI job.
2. Upload the resulting executable JAR.
3. Download and validate the uploaded artifact.
4. Make the same artifact available to the deployment job.

The DEV deployment simulation does not execute another Maven build.

This reduces the risk of different jobs producing different application binaries.

Environment-specific configuration should be supplied externally at runtime rather than by rebuilding the application for each environment.

## 8. DEV Deployment Simulation

The CI workflow includes a DEV job configured to run only when code is pushed to the `develop` branch.

The job uses the GitHub Environment named `DEV`.

It downloads the uploaded JAR, checks that the file exists, calculates its checksum, and prints deployment simulation messages.

This validates the artifact hand-off and the workflow's job dependencies.

**Important:** This is a deployment simulation, not an actual deployment to a DEV server or cloud infrastructure. No external application server or hosting platform is configured by this workflow.

## 9. Artifact Retention and Distribution

GitHub Actions artifacts have a configured retention period of 14 days in this project.

They are useful for:

- Inspecting build outputs.
- Downloading generated JAR files.
- Passing files between workflow jobs.
- Troubleshooting CI failures.
- Validating deployment preparation.

For longer-term distribution, a formal release or package repository can be used.

The project's release workflow is designed to attach the versioned executable JAR to a GitHub Release when a valid release tag is pushed and the Maven project version matches that tag.

## 10. Security and Engineering Considerations

The following practices are important for artifact management:

- Build and test the application before publishing an artifact.
- Use explicit artifact names.
- Validate that expected files exist before deployment.
- Use checksums when comparing artifact integrity.
- Avoid rebuilding the application independently in deployment jobs.
- Keep credentials and database passwords outside the JAR.
- Use GitHub Actions permissions with least privilege.
- Avoid placing secrets in workflow logs.
- Use runtime configuration for environment-specific values.
- Treat workflow artifacts as temporary build outputs unless they are explicitly published through a release or package repository.

## 11. Current Implementation Summary

The project currently supports:

- Maven executable JAR generation.
- Spring Boot executable packaging.
- GitHub Actions artifact upload.
- Artifact download between independent jobs.
- Artifact existence validation.
- SHA-256 checksum calculation.
- Conditional DEV deployment simulation.
- A separate GitHub Release workflow for versioned releases.

Actual deployment infrastructure, environment-specific secret configuration, and production deployment automation are not yet implemented.

## 12. Conclusion

Build artifact management establishes a controlled path from source code to a deployable application package.

The project now demonstrates how Maven generates an executable JAR, how GitHub Actions stores and transfers it between jobs, and how the pipeline validates the artifact before the DEV deployment simulation.

This provides a foundation for introducing actual DEV, QA, UAT, and PRODUCTION deployments in future stages.