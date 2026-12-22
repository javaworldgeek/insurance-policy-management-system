# Insurance Policy Management System (IPMS)

## Project Overview

The Insurance Policy Management System (IPMS) is a learning project
designed to simulate a real-world Property & Casualty (P&C) insurance
policy administration system.

The project follows a structured 30-day implementation roadmap,
progressively introducing insurance business capabilities, enterprise
application architecture, automated testing, CI/CD, containerization,
and deployment practices.

The application is currently implemented as a modular Spring Boot
monolith.

## Technology Stack

  Technology                  Version / Purpose
  --------------------------- --------------------------------
  Java                        21
  Spring Boot                 4.2.0
  Maven                       Maven Wrapper
  Spring Data JPA             Persistence
  Hibernate                   ORM
  PostgreSQL                  16
  Springdoc OpenAPI           3.2.1
  Spring Boot Actuator        Health and monitoring
  JUnit                       Automated testing
  Mockito                     Unit testing and mocking
  Testcontainers              PostgreSQL integration testing
  JaCoCo                      Code coverage
  Docker                      Containerization
  Docker Compose              Local container orchestration
  GitHub Actions              CI/CD
  GitHub Container Registry   Container image publishing

## Implemented Features

### 1. Customer Management

-   Customer creation and retrieval.
-   Customer read APIs.
-   Customer 360 API.

### 2. Insurance Product Management

-   Insurance product retrieval APIs.
-   Product active-status validation.
-   Product effective-date eligibility.
-   Minimum and maximum coverage validation.

### 3. New Business

-   Policy application creation.
-   Application number generation.
-   Application status management.
-   Application status history.
-   Product eligibility validation.

### 4. Risk Assessment

-   Product-specific risk validation for:
    -   Motor insurance.
    -   Health insurance.
    -   Home insurance.
-   Strategy-based risk validator design.
-   Risk assessment persistence.
-   Risk outcomes: `ACCEPTED`, `REFERRED` and `REJECTED`.

Risk assessment is implemented as a separate service capability and is
not automatically triggered by application creation.

### 5. Policy Transactions and Lifecycle

-   Policy identity and policy-period model.
-   Policy period status management.
-   Mid-Term Adjustment (MTA).
-   Policy renewal with creation of a new policy period.
-   Policy cancellation.
-   Policy reinstatement.
-   Out of Sequence (OOS) conflict detection.
-   Policy transaction records and transaction status management.
-   Policy-period versioning using `INITIAL`, `BEFORE` and `AFTER`
    snapshots.
-   Transactional processing and pessimistic policy-period locking.

**Day 15 scope note:** OOS currently performs conflict detection when a
later completed transaction exists on the same policy period. It does
not replay historical transactions or reconstruct and recalculate
subsequent policy state. Idempotency and reversal processing are planned
for Day 16.

### 6. Observability and Exception Handling

-   Centralized exception handling.
-   Standardized API error responses.
-   Request logging and correlation IDs.
-   Spring Boot Actuator endpoints.
-   Application metrics.

### 7. Testing and Quality

-   Unit testing with JUnit and Mockito.
-   Controller and service testing.
-   Repository integration testing.
-   PostgreSQL integration testing using Testcontainers.
-   JaCoCo code coverage reporting.
-   Minimum 90% line coverage quality gate.

### 8. CI/CD and Containerization

-   GitHub Actions CI/CD workflows.
-   Maven build, test and package automation.
-   Build artifact management.
-   Docker image creation and publishing.
-   Docker Compose configuration.

## Architecture

The application follows a modular monolithic architecture using Spring
Boot.

Main application layers:

-   **Controller:** REST API endpoints.
-   **Service:** Business logic and application workflows.
-   **Repository:** Database access using Spring Data JPA.
-   **Entity:** Domain persistence models.
-   **DTO:** API request and response models.
-   **Exception:** Application-specific exceptions and centralized error
    handling.
-   **Configuration:** Application and API configuration.

## Project Structure

Refer to [project-structure.txt](project-structure.txt) for the current
repository structure.

## Documentation

The following documents describe the implemented business capabilities
and architecture:

  --------------------------------------------------------------------------------------------------------------
  Document                                                                   Description
  -------------------------------------------------------------------------- -----------------------------------
  [Policy and Application Lifecycle](docs/policy-lifecycle.md)               Consolidated application and policy
                                                                             lifecycle reference, distinguishing
                                                                             implemented behaviour from proposed
                                                                             design

  [Day 14 -- New Business Overview](docs/day-14-new-business-overview.md)    Day 14 New Business implementation
                                                                             overview

  [Day 14 -- Risk Assessment                                                 Risk assessment design and
  Architecture](docs/day-14-risk-assessment-architecture.md)                 implementation

  [Day 14 -- Testing and                                                     Day 14 testing and verification
  Verification](docs/day-14-testing-and-verification.md)

  [Day 15 -- Policy Transaction                                              Day 15 transaction scope and domain
  Overview](docs/day-15-policy-transaction-overview.md)                      model

  [Day 15 -- Transaction Processing                                          Transaction processing sequence,
  Architecture](docs/day-15-policy-transaction-processing-architecture.md)   atomicity and concurrency handling

  [Day 15 -- Policy Transaction                                              Day 15 transaction endpoints,
  API](docs/day-15-policy-transaction-api-documentation.md)                  requests and responses

  [Day 15 -- Policy Period and                                               Policy periods, statuses, snapshots
  Versioning](docs/day-15-policy-period-and-versioning.md)                   and version numbering

  [Day 15 -- Testing and                                                     Day 15 test coverage and
  Verification](docs/day-15-testing-and-verification.md)                     verification instructions
  --------------------------------------------------------------------------------------------------------------

## Prerequisites

Install the following before running the application:

-   Java 21
-   PostgreSQL 16
-   Docker Desktop (required for container-based execution and
    Testcontainers tests)
-   Git

## Configuration

The application supports environment-specific configuration.

### Local profile

The local profile uses PostgreSQL running on the host machine.

Configure the following environment variable in PowerShell:

``` powershell
$env:DB_PASSWORD = "your_database_password"
```

The default local datasource URL is:

``` text
jdbc:postgresql://localhost:5432/insurance_db
```

The database and required schema must be available before starting the
application.

### Docker profile

Docker-specific settings are maintained in `application-docker.yaml`.

Docker Compose configuration is available in `compose.yaml`. Database
credentials are managed through the configured secret mechanism.

Do not commit database passwords, `.env` files containing secrets, or
secret files to Git.

## How to Run Locally

From the project root:

### Windows PowerShell

``` powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

### Linux / macOS

``` bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The application starts on:

``` text
http://localhost:8080
```

## API Documentation

Once the application is running, access Swagger UI:

<http://localhost:8080/swagger-ui/index.html>

OpenAPI specification:

<http://localhost:8080/v3/api-docs>

## Health and Monitoring

Spring Boot Actuator endpoints are available for application health and
monitoring.

Health endpoint:

``` text
http://localhost:8080/actuator/health
```

## Running Tests

Run the complete test suite:

**Windows PowerShell**

``` powershell
.\mvnw.cmd clean verify
```

**Linux / macOS**

``` bash
./mvnw clean verify
```

The verification lifecycle executes tests, generates the JaCoCo report
and enforces the configured minimum line coverage.

JaCoCo report:

``` text
target/site/jacoco/index.html
```

Docker must be available for tests that use Testcontainers.

## Docker

Build the application Docker image:

``` powershell
docker build -t insurance-policy-service:0.1.0-snapshot .
```

Docker Compose configuration is available in the repository for
container-based execution.

## Project Progress

The project follows a 30-day implementation roadmap.

  -----------------------------------------------------------------------
  Day                     Implementation          Status
  ----------------------- ----------------------- -----------------------
  Day 1--7                Foundation, database,   Completed
                          APIs and application
                          architecture

  Day 8                   Observability and       Completed
                          logging

  Day 9                   Automated testing       Completed

  Day 10                  Integration testing and Completed
                          Testcontainers

  Day 11                  CI/CD fundamentals      Completed

  Day 12                  Artifact management     Completed

  Day 13                  Docker containerization Completed

  Day 14                  New Business and risk   Completed
                          assessment

  Day 15                  Policy transactions:    Implementation and
                          MTA, renewal,           documentation completed
                          cancellation,
                          reinstatement and OOS
  -----------------------------------------------------------------------

## Upcoming Roadmap

The remaining roadmap progressively introduces:

-   **Day 16:** Payment, policy lifecycle enhancements and idempotency.
-   **Day 17:** Configurable workflow engine.
-   **Day 18:** Rule engine.
-   **Day 19:** Premium calculation and underwriting.
-   **Day 20:** Hybrid database-configured asynchronous processing
    framework.
-   **Day 21:** Kafka integration.
-   **Day 22:** Execution logs and audit.
-   **Day 25:** Database deployment and migration management using
    Flyway.

The roadmap remains the agreed 30-day plan. Topics are implemented in
their planned sequence; the list above is not a replacement or
reordering of the remaining assignments.

## Project Objective

The objective is to build a realistic insurance policy administration
system while gaining practical experience in Java, Spring Boot,
PostgreSQL, enterprise architecture, insurance business workflows,
testing, DevOps and cloud-native development.