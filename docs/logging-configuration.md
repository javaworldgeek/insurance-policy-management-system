
# Logging Configuration

## 1. Overview

The Insurance Policy Management System uses SLF4J as its logging abstraction and Logback as its logging implementation.

Spring Boot provides the default logging integration.

## 2. Logging Architecture

The logging architecture consists of:

- SLF4J Logger API
- Logback logging implementation
- Console Appender
- Rolling File Appender
- MDC correlation ID support

## 3. Log Format

The configured log pattern contains:

| Field | Description |
|---|---|
| Timestamp | Date and time of the log |
| Thread | Executing thread |
| Level | Log severity |
| Logger | Source logger |
| Correlation ID | Request correlation identifier |
| Message | Application log message |

## 4. Log Levels

| Level | Usage |
|---|---|
| TRACE | Fine-grained diagnostic information |
| DEBUG | Development troubleshooting |
| INFO | Normal application events |
| WARN | Unexpected but recoverable situations |
| ERROR | Application failures |

Application and framework logging levels are configured through Logback and application configuration.

## 5. Appenders

### Console Appender

Writes application logs to the console.

Useful during local development and container-based deployments.

### Rolling File Appender

Writes logs to:

`logs/insurance-policy-service.log`

Archived logs are compressed under:

`logs/archive/`

## 6. Log Rotation

The rolling file configuration uses:

| Property | Value |
|---|---|
| Maximum file size | 10 MB |
| Archive retention | 30 days |
| Total archive size | 1 GB |
| Archive format | GZIP |

## 7. Sensitive Data Protection

Application logs must not contain:

- Database passwords
- Authentication tokens
- Customer personal information
- Complete request or response bodies containing sensitive data

Only operationally useful information should be logged.

## 8. Production Considerations

- Use environment-specific log levels.
- Integrate with centralized logging.
- Monitor disk usage.
- Validate log rotation under actual workload.
- Define retention according to operational and compliance requirements.