# Day 13 - Docker Fundamentals

## 1. Introduction

Docker is a containerization platform that packages an application and its runtime dependencies into a portable unit called a container.

During Day 13, we introduced Docker into the Insurance Policy Management System (IPMS) project. The objective was to understand containerization and prepare our Spring Boot application for consistent deployment across development, testing, and production environments.

Our application uses Java 21, Spring Boot 4.2.0, Maven, and PostgreSQL 16.

## 2. Learning Objectives

The main objectives of this assignment were:

- Understand containerization and its benefits.
- Understand the difference between virtual machines and containers.
- Learn Docker images, containers, registries, and layers.
- Understand Docker networking and persistent storage.
- Containerize the Spring Boot application.
- Run the application and PostgreSQL using Docker Compose.
- Validate container health and application connectivity.
- Understand image publishing and deployment using GitHub Actions and GHCR.

## 3. What Is Containerization?

Containerization is the process of packaging an application with the dependencies required to execute it.

For our IPMS application, these include:

- Java runtime.
- Spring Boot executable JAR.
- Application configuration.
- Required runtime libraries.

Instead of depending entirely on the configuration of a developer's machine, Docker provides a consistent runtime environment.

### Benefits

1. Consistent execution across environments.
2. Portable application deployment.
3. Isolation between application processes.
4. Easier deployment and rollback.
5. Better utilization of infrastructure.
6. Integration with automated CI/CD pipelines.

## 4. Virtual Machines vs Containers

| Virtual Machines | Containers |
|---|---|
| Virtualize hardware | Isolate application processes |
| Each VM generally runs its own guest OS | Containers share the host kernel |
| Typically larger in size | Typically lighter |
| Slower startup in many scenarios | Generally faster startup |
| Managed using a hypervisor | Managed using a container runtime |

Docker containers are isolated processes. They are not complete virtual machines.

On our Windows 11 development machine, Docker Desktop uses WSL2 to provide the Linux environment required for Linux containers.

## 5. Important Docker Components

### 5.1 Docker Engine

Docker Engine is responsible for building and running containers.

Our development environment used Docker Engine 27.3.1.

### 5.2 Docker Image

An image is a packaged, immutable template used to create containers.

Our IPMS application image:

`insurance-policy-service:0.1.0-snapshot-multistage`

The published image:

`ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887`

### 5.3 Docker Container

A container is a running instance of an image.

Examples from our project:

- `ipms-app`
- `ipms-app-ghcr`
- `ipms-postgres`

Multiple containers can be created from the same image.

### 5.4 Docker Registry

A registry stores and distributes Docker images.

We used GitHub Container Registry (GHCR) to publish our IPMS image.

Registry:

`ghcr.io`

Repository:

`javaworldgeek/insurance-policy-management-system`

## 6. Docker Images and Layers

Docker images are constructed using multiple layers.

Each Dockerfile instruction can create an image layer. Docker can reuse unchanged layers during subsequent builds.

This caching mechanism helps reduce build time.

For example:

```dockerfile
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY app.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

The base image and application artifact contribute to the final image.

### Why Docker Layer Caching Matters

Suppose we modify only the application source code.

Docker can reuse unchanged base image and dependency layers while rebuilding the changed application layers.

Good Dockerfile ordering helps improve build efficiency.

## 7. Docker Architecture

Docker follows a client-server architecture.

The Docker client communicates with the Docker daemon through the Docker API.

The daemon manages:

- Images.
- Containers.
- Networks.
- Volumes.

The Docker registry stores images that can be pulled by Docker clients.

### Common Docker Commands

```powershell
docker version
docker info
docker images
docker ps
docker ps -a
docker pull postgres:16-alpine
docker image inspect postgres:16-alpine
docker container inspect ipms-postgres
docker logs ipms-postgres
```

## 8. IPMS Containerization Architecture

Our Day 13 implementation introduced the following architecture:

```text
                  Developer / CI Pipeline
                           |
                           v
                    Docker Image Build
                           |
                           v
                    GitHub Container
                       Registry
                           |
                           v
                    IPMS Application
                       Container
                           |
                           v
                    Docker Network
                           |
                           v
                    PostgreSQL
                       Container
                           |
                           v
                    Persistent Volume
```

The application connects to PostgreSQL using the Docker Compose service name:

`postgres`

Database URL:

`jdbc:postgresql://postgres:5432/insurance_db`

We use the service name instead of a hardcoded container IP because Docker provides service-name resolution within the Compose network.

## 9. Docker Networking Fundamentals

Docker networking enables containers to communicate with one another.

We created a bridge network:

`ipms-network`

Both the application and PostgreSQL containers connect to this network.

Important concepts:

- Bridge network: allows containers to communicate on an isolated network.
- Port mapping: exposes a container port through the host.
- Docker DNS: resolves service and container names.
- Internal communication: containers can communicate using their internal ports.

Our application exposes port 8080.

PostgreSQL listens on port 5432 inside the Docker network. We did not publish the PostgreSQL port to the host in our Compose configuration.

## 10. Docker Storage Fundamentals

Containers have a writable filesystem layer, but container-local data should not be treated as durable storage.

Docker volumes provide persistent storage independent of the lifecycle of a container.

We created a named volume:

`ipms-postgres-data`

It stores PostgreSQL database files.

This allows database data to survive PostgreSQL container recreation.

Important distinction:

- Image: application template.
- Container: running application instance.
- Volume: persistent data storage.

**Important:** Avoid using `docker compose down -v` during normal development because the `-v` option removes Compose-managed named volumes.

## 11. Docker Compose

Docker Compose allows us to define and manage multiple related containers using a YAML configuration file.

Our project uses `compose.yaml` to define:

- PostgreSQL service.
- Spring Boot application service.
- Docker network.
- PostgreSQL named volume.
- Database password secret.
- Health check.
- Application startup dependency.

Common commands:

```powershell
docker compose config
docker compose up -d
docker compose ps
docker compose logs -f app
docker compose logs -f postgres
docker compose restart app
docker compose stop
docker compose start
```

We use the PostgreSQL health check and Compose dependency condition to ensure the application starts after PostgreSQL becomes healthy.

## 12. Docker Security Fundamentals

Containerization introduces security responsibilities.

Our implementation included:

- Multi-stage Docker build.
- Java runtime image instead of a JDK in the final stage.
- Non-root application user.
- Externalized database configuration.
- Docker secrets for database password delivery.
- `.dockerignore` to exclude unnecessary files and sensitive local configuration.

The application runs using the `spring` user with UID 10001.

The final runtime image does not contain Maven or the JDK compiler.

For production deployments, secret permissions, image vulnerability scanning, access controls, and secret-manager integration must be evaluated according to the hosting platform.

## 13. Docker Commands Used During Day 13

### Image Management

```powershell
docker build -t insurance-policy-service:dev .
docker image ls
docker image inspect insurance-policy-service:dev
docker pull ghcr.io/javaworldgeek/insurance-policy-management-system:sha-b458887
```

### Container Management

```powershell
docker run
docker ps
docker ps -a
docker logs ipms-app
docker inspect ipms-app
docker stop ipms-app
docker start ipms-app
```

### Network Management

```powershell
docker network ls
docker network inspect ipms-network
docker network create sample-network
```

### Volume Management

```powershell
docker volume ls
docker volume inspect ipms-postgres-data
```

## 14. IPMS Validation Results

We validated the containerized application using the following checks:

| Validation | Result |
|---|---|
| Docker image build | Successful |
| Multi-stage Docker build | Successful |
| Non-root runtime user | Verified |
| Docker Compose startup | Successful |
| PostgreSQL health check | Healthy |
| Application database connection | Successful |
| Docker DNS resolution | Successful |
| Persistent PostgreSQL volume | Verified |
| GHCR image publishing | Successful |
| GHCR image pull | Successful |
| Application health endpoint | UP |
| Readiness endpoint | UP |

The GHCR image was also tested separately using the existing Docker network and PostgreSQL container.

The application started successfully, established a HikariCP connection, and returned `UP` from its health endpoint.

## 15. Key Learnings

By completing this assignment, we learned:

1. Containerization packages applications into portable runtime units.
2. Docker images are templates; containers are their running instances.
3. Docker layer caching improves build efficiency.
4. Docker networking enables service-to-service communication.
5. Docker volumes preserve database data beyond container recreation.
6. Docker Compose simplifies multi-container application management.
7. Multi-stage builds separate build-time dependencies from runtime dependencies.
8. Non-root execution reduces container privileges.
9. Container images can be published and distributed through registries.
10. Docker can be integrated into an automated CI/CD workflow.

## 16. Scope and Future Enhancements

The Day 13 implementation establishes a containerized deployment foundation for IPMS.

The following are potential future enhancements:

- Kubernetes orchestration.
- Centralized application logging.
- Container vulnerability scanning.
- Resource limits and requests.
- Production-grade secret management.
- Container image signing and verification.
- Automated deployment to a cloud environment.
- Blue-green or rolling deployment with actual traffic management.

These are future enhancements and are not claimed as completed Day 13 implementations.

## 17. Conclusion

Day 13 introduced Docker-based containerization into the Insurance Policy Management System.

We built a multi-stage Docker image, executed the application and PostgreSQL using Docker Compose, configured networking and persistent storage, externalized configuration and secrets, validated container-based integration testing, and published the application image to GitHub Container Registry through GitHub Actions.

This provides the foundation for deploying IPMS consistently across different environments and progressing towards container orchestration and cloud-native deployment.
