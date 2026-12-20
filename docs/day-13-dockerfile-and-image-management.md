# Day 13 - Dockerfile and Image Management

## 1. Introduction

A Dockerfile is a text file containing instructions used to build a Docker image.

During Day 13, we created a Dockerfile for the Insurance Policy Management System (IPMS), implemented a multi-stage build, configured a non-root runtime user, and published the resulting image to GitHub Container Registry (GHCR).

Our objective was to create a repeatable and portable container image for the Spring Boot application.

## 2. Learning Objectives

- Understand Dockerfile instructions.
- Build Docker images from application source code.
- Understand Docker image layers and caching.
- Implement multi-stage Docker builds.
- Separate build-time and runtime dependencies.
- Configure a non-root application user.
- Use `.dockerignore` to control build context.
- Tag, inspect, and distribute Docker images.
- Understand image versioning and registry publishing.

## 3. Dockerfile Fundamentals

A Dockerfile contains a sequence of instructions that define how an image should be constructed.

Important instructions:

| Instruction | Purpose |
|---|---|
| FROM | Selects the base image |
| WORKDIR | Sets the working directory |
| COPY | Copies files into the image |
| RUN | Executes commands during image construction |
| ENV | Defines environment variables |
| EXPOSE | Documents the application port |
| USER | Sets the runtime user |
| ENTRYPOINT | Defines the container startup command |
| CMD | Provides default command arguments |

## 4. Our IPMS Dockerfile

We implemented a multi-stage Dockerfile.

```dockerfile
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN chmod +x ./mvnw

COPY src/ src/

RUN ./mvnw -B -ntp clean package -DskipTests

FROM eclipse-temurin:21-jre AS runtime

WORKDIR /app

RUN groupadd --system spring && \
    useradd --system --gid spring --create-home --uid 10001 spring

RUN mkdir -p /app/logs/archive && \
    chown -R spring:spring /app/logs

COPY --from=builder --chown=spring:spring \
    /workspace/target/insurance-policy-service-0.1.0-SNAPSHOT.jar \
    app.jar

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Explanation

**Builder stage**

```dockerfile
FROM eclipse-temurin:21-jdk AS builder
```

Uses a Java 21 JDK image to build the application.

The Maven Wrapper and project source code are copied into the builder environment.

```dockerfile
RUN ./mvnw -B -ntp clean package -DskipTests
```

Builds the executable Spring Boot JAR.

Tests are skipped in this Docker build because the GitHub Actions Maven CI job already performs the full verification before the Docker publishing job.

**Runtime stage**

```dockerfile
FROM eclipse-temurin:21-jre AS runtime
```

Uses a Java runtime image rather than a JDK image.

The executable JAR is copied from the builder stage.

```dockerfile
COPY --from=builder --chown=spring:spring \
    /workspace/target/insurance-policy-service-0.1.0-SNAPSHOT.jar \
    app.jar
```

Only the application artifact is copied into the final runtime stage.

Maven and the JDK compiler are not included in the final image.

## 5. Understanding Multi-Stage Builds

A multi-stage build uses multiple `FROM` instructions in a Dockerfile.

Each stage can have a different responsibility.

Our implementation has two stages:

| Stage | Base image | Responsibility |
|---|---|---|
| Builder | eclipse-temurin:21-jdk | Compile and package application |
| Runtime | eclipse-temurin:21-jre | Execute application |

### Benefits

1. Separates build and runtime environments.
2. Avoids including unnecessary build tools in the final image.
3. Reduces the runtime attack surface.
4. Makes the Dockerfile easier to maintain.
5. Supports reproducible image construction.

### Important Observation

Our multi-stage implementation did not produce a significant reduction in the measured final image size compared with the earlier JRE-based image.

The measured image sizes were approximately:

- Earlier JRE-based image: 168,681,374 bytes.
- Multi-stage image: 168,685,420 bytes.

The multi-stage image was approximately 4 KB larger in that comparison.

The primary benefit was therefore separation of build-time tooling from the final runtime image, rather than a measurable size reduction.

## 6. Docker Build Context and .dockerignore

Docker sends a build context to the Docker daemon when building an image.

The `.dockerignore` file controls which files are excluded from that context.

Our `.dockerignore`:

```text
*
!pom.xml
!mvnw
!.mvn/
!.mvn/**
!src/
!src/**
!Dockerfile
!.dockerignore
```

This allowlist approach ensures that only the files required for the Docker build are included.

It also prevents local configuration and secret files from being copied into the build context.

Important exclusions include:

- `.env`
- `secrets/`
- `.git`
- Local development files not required for the build.

Keeping sensitive files outside the Docker build context is an important security practice.

## 7. Non-Root Container Execution

By default, a container may execute processes with elevated privileges if no non-root user is configured.

Running application processes as root unnecessarily increases security risk.

We created a dedicated system user:

```dockerfile
RUN groupadd --system spring && \
    useradd --system --gid spring --create-home --uid 10001 spring
```

We then configured:

```dockerfile
USER spring
```

The application runs as the `spring` user with UID 10001.

### Benefits

- Reduces unnecessary privileges.
- Limits the impact of application compromise.
- Follows container security best practices.
- Separates application execution from administrative operations.

We verified the user configuration through Docker image inspection.

## 8. Docker Image Build Process

We built the IPMS image using:

```powershell
docker build -t insurance-policy-service:0.1.0-snapshot-multistage .
```

The command components:

- `docker build`: builds an image.
- `-t`: assigns a repository name and tag.
- `insurance-policy-service`: image name.
- `0.1.0-snapshot-multistage`: image tag.
- `.`: current directory as the build context.

### Verify the image

```powershell
docker image ls
docker image inspect insurance-policy-service:0.1.0-snapshot-multistage
```

## 9. Docker Image Layers and Caching

Docker images consist of layers.

Docker can reuse unchanged layers from earlier builds.

For example, the following instructions:

```dockerfile
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x ./mvnw
COPY src/ src/
RUN ./mvnw -B -ntp clean package -DskipTests
```

separate project build configuration from source code copying.

Changes to source code can invalidate later build layers without necessarily invalidating all earlier layers.

Good layer ordering helps improve build efficiency.

For larger applications, dependency caching and BuildKit cache mounts can further optimize builds.

## 10. Docker Image Tagging

A Docker image can have multiple tags.

A tag identifies a particular image reference.

Examples from our local environment:

```text
insurance-policy-service:0.1.0-snapshot
insurance-policy-service:0.1.0-snapshot-multistage
insurance-policy-service:dev
insurance-policy-service:0.1.0-rc1
```

Tags help distinguish development, release candidate, and versioned images.

### Recommended Tagging Strategy

| Tag | Purpose |
|---|---|
| dev | Development image |
| 0.1.0-SNAPSHOT | Snapshot build |
| 0.1.0-rc1 | Release candidate |
| 0.1.0 | Versioned release |
| sha-commit | Immutable commit identification |

For deployment traceability, commit-based image references are preferable to relying only on a mutable tag such as `develop`.

## 11. GitHub Container Registry

We used GitHub Container Registry to store and distribute the IPMS Docker image.

Registry:

`ghcr.io`

Published image:

`ghcr.io/javaworldgeek/insurance-policy-management-system`

The image was published using GitHub Actions and the repository's `GITHUB_TOKEN`.

### Published Tags

The successful develop pipeline published:

```text
ghcr.io/javaworldgeek/insurance-policy-management-system:develop

ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

The commit-based tag identifies the image built from the develop merge commit.

## 12. Pulling and Inspecting the Published Image

We pulled the published image using:

```powershell
docker pull ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

We then inspected it:

```powershell
docker image ls

docker image inspect ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

The verified image properties included:

| Property | Verified value |
|---|---|
| Runtime user | spring |
| User ID | 10001 |
| Working directory | /app |
| Entrypoint | java -jar app.jar |
| Exposed port | 8080 |
| Architecture | amd64 |
| Image size | Approximately 569 MB |

The pulled image digest was:

`sha256:1b265054a8319ed1c2b5d7a81d52b274f1e2100719a95f755219d3b0ec0949a9`

The digest identifies the exact image manifest that was retrieved.

## 13. Running the Published Image

We started the published GHCR image alongside our existing application and PostgreSQL containers.

The new application container used:

- Container name: `ipms-app-ghcr`
- Host port: `8081`
- Container port: `8080`
- Docker network: `ipms-network`
- Database service: `postgres`
- Active Spring profile: `docker`

The application successfully connected to PostgreSQL using HikariCP.

We verified:

```powershell
Invoke-RestMethod http://localhost:8081/actuator/health
```

The health endpoint returned:

`UP`

We also verified the readiness endpoint.

## 14. Docker Image Security Considerations

Important practices for production-ready images:

1. Use trusted and maintained base images.
2. Prefer minimal runtime images where practical.
3. Run application processes as non-root users.
4. Exclude secrets from Docker build contexts.
5. Avoid hardcoding credentials in Dockerfiles.
6. Scan images for known vulnerabilities.
7. Pin base images by digest when reproducibility requirements justify it.
8. Use immutable image references for production deployment.
9. Restrict registry permissions.
10. Rebuild images regularly to incorporate security updates.

Our Day 13 implementation established the non-root runtime, multi-stage build, and secret-exclusion foundations.

Image vulnerability scanning and image signing remain future enhancements.

## 15. Troubleshooting

### Docker build fails

Check:

```powershell
docker version
docker info
```

Verify the Docker daemon is running and the Dockerfile is available.

### Maven Wrapper permission issue

For Linux-based builds, ensure the wrapper is executable:

```dockerfile
RUN chmod +x ./mvnw
```

The repository `.gitattributes` also maintains LF line endings for the Maven Wrapper.

### Image not found

Check the exact repository and tag:

```powershell
docker image ls
docker pull ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

### Container exits after startup

Inspect logs:

```powershell
docker logs ipms-app-ghcr
```

Inspect the container configuration:

```powershell
docker inspect ipms-app-ghcr
```

## 16. Key Learnings

1. Dockerfiles define repeatable image construction.
2. Multi-stage builds separate compilation from execution.
3. JRE-based runtime images avoid unnecessary compiler tooling.
4. `.dockerignore` controls build context and reduces accidental file exposure.
5. Non-root execution improves container security.
6. Docker layer caching improves build efficiency.
7. Tags help manage image versions.
8. Commit-based tags improve deployment traceability.
9. GHCR provides centralized image distribution.
10. Image digests identify exact image content.

## 17. Conclusion

We successfully created a multi-stage Docker image for the IPMS Spring Boot application.

The final image uses Java 21 JRE, runs with a dedicated non-root user, and contains the executable Spring Boot JAR.

We published the image to GitHub Container Registry through GitHub Actions, pulled it locally, inspected its configuration, and validated its ability to connect to PostgreSQL.

This establishes the Docker image management foundation required for automated container deployment.
