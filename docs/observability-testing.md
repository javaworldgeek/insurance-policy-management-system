
# Observability Testing and Verification

## 1. Objective

This document records the verification activities performed for Day 08.

## 2. Build Verification

Command:

`mvn clean verify`

Result:

`BUILD SUCCESS`

Test summary:

- Tests executed: 1
- Failures: 0
- Errors: 0
- Skipped: 0

## 3. Application Startup

Verified:

- Spring Boot application startup
- PostgreSQL connectivity
- JPA repository initialization
- HikariCP connection pool initialization
- Actuator endpoint initialization

## 4. Correlation ID Testing

### Test 1: Valid correlation ID

Provided:

`INSURANCE-REQ-001`

Expected: Same ID returned in the response header.

Result: Passed.

### Test 2: Missing correlation ID

Expected: Application generates a UUID.

Result: Passed.

### Test 3: Invalid correlation ID

Expected: Invalid value replaced with a generated UUID.

Result: Passed.

## 5. Request Logging Testing

Verified:

- HTTP method logging
- Request URI logging
- Response status logging
- Request duration logging
- Correlation ID in application logs

Result: Passed.

## 6. Exception Logging Testing

Verified:

- Customer not found exception
- Validation exception
- Malformed JSON request handling
- Correlation ID in exception logs

Result: Passed.

## 7. Actuator Testing

### Health

Command:

`curl.exe http://localhost:8080/actuator/health`

Expected: UP status.

Result: Passed.

### Application Information

Command:

`curl.exe http://localhost:8080/actuator/info`

Expected: Application name, description and version.

Result: Passed.

### HTTP Metrics

Command:

`curl.exe http://localhost:8080/actuator/metrics/http.server.requests`

Expected: HTTP request measurements.

Result: Passed.

### Database Pool Metrics

Commands:

`curl.exe http://localhost:8080/actuator/metrics/hikaricp.connections.active`

`curl.exe http://localhost:8080/actuator/metrics/hikaricp.connections.idle`

Result: Passed.

### Custom Business Metric

Command:

`curl.exe http://localhost:8080/actuator/metrics/insurance.customers.created`

Verification:

- Initial count: 0
- After successful customer creation: 1

Result: Passed.

The counter resets after application restart because it is maintained in application memory.

## 8. File Logging

Verified that the application writes logs using the configured Logback appenders.

Rolling and retention behaviour should also be tested under sufficient log volume before production deployment.

## 9. Outstanding Production Hardening

- Actuator authentication and authorization
- Centralized log aggregation
- Monitoring and alerting
- Automated integration tests for observability components
- Production log rotation load testing

## 10. Conclusion

The Day 08 observability implementation passed the available build and manual verification activities.