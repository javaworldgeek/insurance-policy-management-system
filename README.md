# Insurance Policy Management System (IPMS)

## Project Overview

The Insurance Policy Management System (IPMS) is a learning project designed to simulate a real-world Property & Casualty (P&C) insurance policy administration system.

The project follows a structured 30-day implementation roadmap, progressively introducing insurance business capabilities, enterprise application architecture, automated testing, CI/CD, containerization, and deployment practices.

The application is currently implemented as a modular Spring Boot monolith.

## Technology Stack

| Technology | Version / Purpose |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Maven | Maven Wrapper |
| Spring Data JPA | Persistence |
| Hibernate | ORM |
| PostgreSQL | 16 |
| Springdoc OpenAPI | 3.2.1 |
| Spring Boot Actuator | Health and monitoring |
| JUnit | Automated testing |
| Mockito | Unit testing and mocking |
| Testcontainers | PostgreSQL integration testing |
| JaCoCo | Code coverage |
| Docker | Containerization |
| Docker Compose | Local container orchestration |
| GitHub Actions | CI/CD |
| GitHub Container Registry | Container image publishing |

## Implemented Features

### 1. Customer Management
- Customer creation and retrieval.
- Customer read APIs.
- Customer 360 API.

### 2. Insurance Product Management
- Insurance product retrieval APIs.
- Product active-status validation.
- Product effective-date eligibility.
- Minimum and maximum coverage validation.

### 3. New Business
- Policy application creation.
- Application number generation.
- Application status management.
- Application status history.
- Product eligibility validation.

### 4. Risk Assessment
- Product-specific risk validation for:
  - Motor insurance.
  - Health insurance.
  - Home insurance.
- Strategy-based risk validator design.
- Risk assessment persistence.
- Risk outcomes: ACCEPTED, REFERRED and REJECTED.

Risk assessment is implemented as a separate service capability and is not automatically triggered by application creation.

### 5. Observability and Exception Handling
- Centralized exception handling.
- Standardized API error responses.
- Request logging and correlation IDs.
- Spring Boot Actuator endpoints.
- Application metrics.

### 6. Testing and Quality
- Unit testing with JUnit and Mockito.
- Controller and service testing.
- Repository integration testing.
- PostgreSQL integration testing using Testcontainers.
- JaCoCo code coverage reporting.
- Minimum 90% line coverage quality gate.

### 7. CI/CD and Containerization
- GitHub Actions CI/CD workflows.
- Maven build, test and package automation.
- Build artifact management.
- Docker image creation and publishing.
- Docker Compose configuration.

## Architecture

The application follows a modular monolithic architecture using Spring Boot.

Main application layers:

- **Controller:** REST API endpoints.
- **Service:** Business logic and application workflows.
- **Repository:** Database access using Spring Data JPA.
- **Entity:** Domain persistence models.
- **DTO:** API request and response models.
- **Exception:** Application-specific exceptions and centralized error handling.
- **Configuration:** Application and API configuration.

## Project Structure

Refer to [project-structure.txt](project-structure.txt) for the current repository structure.

## Prerequisites

Install the following before running the application:

- Java 21
- PostgreSQL 16
- Docker Desktop (required for container-based execution and Testcontainers tests)
- Git

## Configuration

The application supports environment-specific configuration.

### Local profile

The local profile uses PostgreSQL running on the host machine.

Configure the following environment variables in PowerShell:

```powershell
$env:DB_PASSWORD = "your_database_password"
```

The default local datasource URL is:

```text
jdbc:postgresql://localhost:5432/insurance_db
```

The database and required schema must be available before starting the application.

### Docker profile

Docker-specific settings are maintained in `application-docker.yaml`.

Docker Compose configuration is available in `compose.yaml`. Database credentials are managed through the configured secret mechanism.

Do not commit database passwords, `.env` files containing secrets, or secret files to Git.

## How to Run Locally

From the project root:

### Windows PowerShell

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

### Linux / macOS

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The application starts on:

```text
http://localhost:8080
```

## API Documentation

Once the application is running, access Swagger UI:

[http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

OpenAPI specification:

[http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

## Health and Monitoring

Spring Boot Actuator endpoints are available for application health and monitoring.

Health endpoint:

```text
http://localhost:8080/actuator/health
```

## Running Tests

Run the complete test suite:

**Windows PowerShell**

```powershell
.\mvnw.cmd clean verify
```

**Linux / macOS**

```bash
./mvnw clean verify
```

The verification lifecycle executes tests, generates the JaCoCo report and enforces the configured minimum line coverage.

JaCoCo report:

```text
target/site/jacoco/index.html
```

Docker must be available for tests that use Testcontainers.

## Docker

Build the application Docker image:

```powershell
docker build -t insurance-policy-service:0.1.0-snapshot .
```

Docker Compose configuration is available in the repository for container-based execution.

## Project Progress

The project follows a 30-day implementation roadmap.

| Day | Implementation | Status |
|---|---|---|
| Day 1–7 | Foundation, database, APIs and application architecture | Completed |
| Day 8 | Observability and logging | Completed |
| Day 9 | Automated testing | Completed |
| Day 10 | Integration testing and Testcontainers | Completed |
| Day 11 | CI/CD fundamentals | Completed |
| Day 12 | Artifact management | Completed |
| Day 13 | Docker containerization | Completed |
| Day 14 | New Business and risk assessment | Completed |
| Day 15 onwards | Policy transactions and subsequent insurance capabilities | Planned / In progress |

## Future Enhancements

The remaining roadmap progressively introduces:

- Mid-Term Adjustments (MTA).
- Policy renewals.
- Policy cancellation and reinstatement.
- Out-of-sequence transactions.
- Payment processing and policy lifecycle management.
- Configurable workflow and rule engines.
- Premium calculation.
- Asynchronous processing.
- Event-driven integration using Kafka.
- Execution logging and audit capabilities.
- Database deployment and migration management.

## Project Objective

The objective is to build a realistic insurance policy administration system while gaining practical experience in Java, Spring Boot, PostgreSQL, enterprise architecture, insurance business workflows, testing, DevOps and cloud-native development.