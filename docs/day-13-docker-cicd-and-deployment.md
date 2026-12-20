# Day 13 - Docker CI/CD and Deployment

## 1. Introduction

Continuous Integration and Continuous Deployment (CI/CD) automate the process of building, testing, packaging, and deploying applications.

During Day 13, we extended the IPMS GitHub Actions pipeline to build Docker images and publish them to GitHub Container Registry (GHCR).

We also pulled the published image, deployed it alongside the existing application, verified database connectivity, and performed a basic deployment and rollback simulation.

## 2. Learning Objectives

- Understand Docker-based CI/CD architecture.
- Integrate Docker builds into GitHub Actions.
- Publish images to GitHub Container Registry.
- Understand GitHub Actions permissions and authentication.
- Implement image tagging strategies.
- Understand immutable image references.
- Pull and inspect published images.
- Perform a container deployment simulation.
- Validate application health and readiness.
- Understand deployment promotion and rollback.

## 3. Docker CI/CD Architecture

Our pipeline builds and validates the application before creating and publishing its Docker image.

The overall flow:

```text id="8nbgtt"
             Developer Push / Pull Request
                         |
                         v
                  GitHub Actions
                         |
                         v
                   Maven CI Build
                         |
                         v
                Automated Verification
                         |
                         v
                  Docker Build
                         |
                         v
                 Image Validation
                         |
                         v
                 Publish to GHCR
                         |
                         v
                  Deployment
                    Simulation
                         |
                         v
                Health Verification
```

## 4. GitHub Actions Workflow

Our workflow is located at:

`.github/workflows/ci.yml`

It supports:

- Pushes to feature branches.
- Pushes to develop.
- Pull requests targeting develop.
- Version tags matching `v*`.
- Manual execution using `workflow_dispatch`.

The workflow includes the following jobs:

| Job | Responsibility |
|---|---|
| ci | Maven build and automated verification |
| artifact_validation | Download and validate build artifact |
| docker | Build and optionally publish Docker image |
| deploy_dev | Simulate development deployment |

## 5. Maven CI Job

The Maven CI job performs the application build and verification.

It uses:

- actions/checkout@v5
- actions/setup-java@v5
- Maven Wrapper
- Java 21
- JUnit
- Testcontainers
- JaCoCo

The build command:

```powershell id="99ibp6"
.\mvnw.cmd -B -ntp clean verify
```

The Maven verification stage executes automated tests and validates the application package.

The generated executable JAR is uploaded as a GitHub Actions artifact.

## 6. Artifact Validation

The artifact validation job downloads the JAR produced by the Maven CI job.

It verifies that the artifact exists and calculates its SHA-256 checksum.

This establishes a validation point before Docker image publishing.

The artifact and Docker image are separate deliverables:

- JAR: executable application package.
- Docker image: application package together with its runtime environment.

Our current Docker build job rebuilds the JAR inside its multi-stage Docker build. The artifact validation job independently verifies the Maven-produced JAR.

A future optimization could make the Docker build consume the previously validated JAR directly, avoiding duplicate compilation.

## 7. Docker Build and Publish

We integrated Docker Buildx into GitHub Actions.

The workflow uses:

- docker/setup-buildx-action@v3
- docker/metadata-action@v5
- docker/login-action@v3
- docker/build-push-action@v6

The Docker job builds the application image.

Publishing is enabled for develop pushes and version-tag pushes.

Feature branch builds and pull request builds validate the Docker build without publishing the image.

### Why separate build and publish?

Not every code change should automatically become a distributable image.

The pipeline can validate changes on feature branches while publishing only from approved integration or release events.

## 8. GitHub Container Registry Authentication

We used GitHub Container Registry.

Registry:

`ghcr.io`

Repository:

`javaworldgeek/insurance-policy-management-system`

The workflow authenticates using the GitHub-provided `GITHUB_TOKEN`.

The Docker publishing job requires scoped permissions:

```yaml id="v8yp10"
permissions:
  contents: read
  packages: write
```

### Explanation

- `contents: read` allows the workflow to read repository contents.
- `packages: write` allows publishing packages to GitHub Container Registry.

Using the GitHub token avoids hardcoding a personal access token in the workflow.

## 9. Docker Image Tagging Strategy

The pipeline generates image tags based on the triggering Git reference.

Our tagging strategy includes:

| Tag | Purpose |
|---|---|
| develop | Latest published develop image |
| sha-commit | Identifies a specific commit |
| Semantic version | Identifies a release |
| latest | Used for version-tag release publishing |

The actual published tags included:

```text id="v50h6w"
develop

sha-b458887
```

The commit-based tag identifies the image built from the develop merge commit.

### Mutable vs Immutable Tags

A tag such as `develop` is mutable because a later build can update its reference.

A commit-based tag is more useful for deployment traceability.

For stronger deployment reproducibility, use the image digest.

## 10. Successful GHCR Publishing

The Day 13 Docker publishing workflow completed successfully.

The published image:

`ghcr.io/javaworldgeek/insurance-policy-management-system`

Published tags:

- `develop`
- `sha-b458887`

The image digest:

`sha256:1b265054a8319ed1c2b5d7a81d52b274f1e2100719a95f755219d3b0ec0949a9`

The GHCR package was verified as public.

The pipeline completed its four jobs successfully:

1. Maven build.
2. Artifact validation.
3. Docker build and publish.
4. Development deployment simulation.

## 11. Pulling the Published Image

We pulled the exact commit-based image:

```powershell id="h9x0f4"
docker pull ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

We then inspected the image:

```powershell id="x85z5e"
docker image ls

docker image inspect ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

Verified properties:

| Property | Result |
|---|---|
| Runtime user | spring |
| UID | 10001 |
| Working directory | /app |
| Entrypoint | java -jar app.jar |
| Exposed port | 8080 |
| Architecture | amd64 |
| Image size | Approximately 569 MB |

The pulled image digest matched the digest reported during publishing.

This confirmed that the image was successfully distributed through GHCR.

## 12. Deployment Simulation

We performed a deployment simulation using the published GHCR image.

The existing local Compose application continued running on host port 8080.

The new GHCR-based application was started on host port 8081.

### Deployment configuration

| Component | Existing deployment | New deployment |
|---|---|---|
| Application container | ipms-app | ipms-app-ghcr |
| Host port | 8080 | 8081 |
| Container port | 8080 | 8080 |
| Database | Existing PostgreSQL | Existing PostgreSQL |
| Network | ipms-network | ipms-network |
| Image | Local multi-stage image | GHCR image |

The PostgreSQL container remained:

`ipms-postgres`

Both application containers used the same PostgreSQL service through the Docker network.

### Why use a separate port?

Running the new image on port 8081 allowed us to test it without replacing the existing application running on port 8080.

This avoided disrupting the existing local deployment.

## 13. Starting the GHCR Application Container

The new application container was started using:

```powershell id="m74l7g"
$secretPath = (Resolve-Path .\secrets\db_password.txt).Path

docker run -d `
  --name ipms-app-ghcr `
  --network ipms-network `
  -p 8081:8080 `
  --mount "type=bind,source=$secretPath,target=/run/secrets/spring.datasource.password,readonly" `
  -e SPRING_PROFILES_ACTIVE=docker `
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/insurance_db `
  -e SPRING_DATASOURCE_USERNAME=postgres `
  ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

The database password was mounted from the local secret file.

The application used the Docker profile and connected to the PostgreSQL service using Docker DNS.

The actual database username was supplied through the environment variable used in the local exercise.

## 14. Deployment Validation

We checked the application logs:

```powershell id="6i2cku"
docker logs --tail 100 ipms-app-ghcr
```

The logs confirmed:

- Spring Boot started successfully.
- Docker profile was active.
- HikariCP started.
- PostgreSQL connection was established.
- Tomcat started on port 8080 inside the container.

We validated application health:

```powershell id="7k6w8u"
Invoke-RestMethod http://localhost:8081/actuator/health
```

Result:

`UP`

We also checked readiness:

```powershell id="zkv9ke"
Invoke-RestMethod http://localhost:8081/actuator/health/readiness
```

Result:

`UP`

The existing application on port 8080 also continued returning `UP`.

## 15. Deployment and Rollback Simulation

After validating the new container, we stopped it:

```powershell id="rlfov5"
docker stop ipms-app-ghcr
```

We verified that:

- The new container stopped successfully.
- The original application remained available.
- The original application's health endpoint returned `UP`.
- PostgreSQL remained running and healthy.

This demonstrated that we could stop the newly tested container while retaining the existing application.

### Important scope clarification

This was a side-by-side deployment and rollback simulation.

It demonstrated image-based deployment, health validation, and the ability to stop the new container while preserving the existing application.

It was not a complete production blue-green deployment because we did not configure a load balancer, reverse proxy, or automated traffic switch.

A production blue-green deployment would additionally require:

1. Separate deployment environments.
2. Traffic routing through a load balancer or ingress.
3. Health validation before traffic switching.
4. Controlled traffic promotion.
5. A rollback mechanism to restore the previous application version.

## 16. Deployment Strategies

Important deployment strategies include:

### 16.1 Recreate Deployment

The existing application is stopped and replaced with a new version.

This is simple but may introduce downtime.

### 16.2 Rolling Deployment

Application instances are updated gradually.

This can reduce downtime when sufficient healthy instances remain available.

### 16.3 Blue-Green Deployment

Two environments are maintained:

- Blue: current production version.
- Green: new version.

Traffic is switched to the new environment after validation.

### 16.4 Canary Deployment

A small percentage of traffic is directed to the new version first.

The deployment is expanded if validation and monitoring remain healthy.

These are deployment concepts. Our Day 13 implementation performed a side-by-side deployment simulation rather than implementing all these strategies.

## 17. Rollback Considerations

Docker images provide a convenient basis for version rollback.

A deployment can reference a previously validated image tag or digest.

For example:

```text id="gq0v7q"
ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

A rollback should restore the previously approved image reference.

However, application rollback is not always sufficient.

Database schema changes must also be backward-compatible or have a coordinated rollback strategy.

Production rollback planning should include:

- Previous image reference.
- Database migration compatibility.
- Configuration compatibility.
- Secret availability.
- Health checks.
- Traffic routing.
- Monitoring and alerting.

## 18. Troubleshooting

### Docker image pull fails

Check registry access and the image reference:

```powershell id="j0zhcf"
docker pull ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

### Container exits unexpectedly

Inspect:

```powershell id="nbq3vw"
docker ps -a
docker logs ipms-app-ghcr
docker inspect ipms-app-ghcr
```

### Application health check fails

Check application logs, database connectivity, active Spring profile, and secret mount configuration.

### Port is already allocated

Inspect the host port:

```powershell id="m6jb1g"
netstat -ano | findstr :8081
```

Choose another available host port if required.

### GHCR publishing fails

Verify:

- GitHub Actions permissions.
- Registry authentication.
- Package access.
- Image repository name.
- Workflow trigger conditions.

## 19. Key Learnings

1. CI/CD automates application build and verification.
2. Docker images can be built as part of GitHub Actions.
3. GHCR provides centralized image storage.
4. Scoped GitHub Actions permissions support secure publishing.
5. Commit-based tags improve deployment traceability.
6. Image digests identify exact image content.
7. Published images can be pulled and deployed independently of the source build environment.
8. Health endpoints help validate deployments.
9. Side-by-side deployment enables safe testing of a new image.
10. Production rollback requires coordination between application, database, configuration, and traffic routing.

## 20. Conclusion

We successfully extended the IPMS CI/CD pipeline to build and publish Docker images through GitHub Actions.

The application image was published to GHCR, pulled locally, inspected, and deployed alongside the existing application.

We validated application startup, database connectivity, health, and readiness. We also stopped the newly deployed container while confirming that the original application and PostgreSQL remained healthy.

Day 13 established the foundation for containerized application builds, image distribution, and deployment automation.
