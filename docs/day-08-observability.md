
# Day 08 - Logging, Monitoring and Observability

## 1. Objective

The objective of Day 08 is to make the Insurance Policy Management System more observable and operationally manageable.

The implementation covers application logging, request tracing, centralized exception logging, application health monitoring and business metrics.

## 2. Scope

The following capabilities were implemented:

- SLF4J and Logback
- Structured application logging
- Request logging using OncePerRequestFilter
- Correlation IDs using MDC
- Centralized exception logging
- Spring Boot Actuator
- Health and application metrics
- Custom Micrometer business metrics
- Rolling file logging

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| SLF4J | Logging abstraction |
| Logback | Logging implementation |
| Spring Boot Actuator | Application monitoring |
| Micrometer | Metrics instrumentation |
| MDC | Request correlation |
| PostgreSQL | Application database |

## 4. Architecture Overview

The observability implementation follows this flow:

1. An HTTP request reaches the application.
2. RequestLoggingFilter identifies or generates a correlation ID.
3. The correlation ID is stored in MDC.
4. Application components write logs using SLF4J.
5. Logback writes logs to the console and rolling log files.
6. GlobalExceptionHandler records application exceptions.
7. Micrometer collects technical and business metrics.
8. Actuator exposes configured monitoring endpoints.

## 5. Implemented Components

### RequestLoggingFilter

Captures incoming HTTP requests and their completion status, including execution duration.

### GlobalExceptionHandler

Provides centralized exception handling and logging for application errors.

### CustomerService

Includes a custom Micrometer counter to track successful customer creation operations.

### Logback Configuration

Configures console logging and rolling file logging with compressed archives.

### Spring Boot Actuator

Exposes health, information and metrics endpoints.

## 6. Verification

The following checks were performed:

- Application startup successful.
- PostgreSQL connection successful.
- Request correlation ID verified.
- Generated correlation ID verified.
- Invalid correlation ID handling verified.
- Customer creation API verified.
- Validation exception logging verified.
- Not-found exception logging verified.
- Actuator health endpoint verified.
- Actuator info endpoint verified.
- Technical metrics verified.
- Custom customer creation counter verified.
- Maven clean verify successful.

## 7. Production Considerations

Before production deployment:

- Protect Actuator endpoints.
- Avoid logging customer PII and credentials.
- Configure environment-specific logging levels.
- Verify log rotation and retention.
- Integrate with centralized log management.
- Configure monitoring alerts.

## 8. Build Verification

Command:

`mvn clean verify`

Result: BUILD SUCCESS.

Test summary: 1 test executed, 0 failures, 0 errors.

## 9. Git Information

Feature branch: `feature/day-08-observability`

Feature commit: `12314fd`

Target branch: `develop`

Implementation PR: Successfully merged.

## 10. Conclusion

Day 08 introduced application logging, request correlation, exception logging and monitoring capabilities into the Insurance Policy Management System.