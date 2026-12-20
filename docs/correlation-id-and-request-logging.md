
# Correlation ID and Request Logging

## 1. Overview

The application implements request logging using Spring's OncePerRequestFilter.

A correlation ID is used to identify and trace an individual HTTP request through application logs.

## 2. Correlation ID Header

The application uses:

`X-Correlation-ID`

### Incoming correlation ID

If a valid correlation ID is provided by the client, the application reuses it.

### Generated correlation ID

If the header is missing or invalid, the application generates a UUID.

## 3. Correlation ID Validation

The accepted format is:

`[A-Za-z0-9._-]{1,64}`

This restricts the identifier to a maximum of 64 permitted characters.

## 4. MDC Integration

Mapped Diagnostic Context (MDC) stores the correlation ID for the current request thread.

Logback retrieves it using:

`%X{correlationId}`

This allows application logs to include the same correlation ID.

## 5. Request Lifecycle

1. HTTP request enters RequestLoggingFilter.
2. The filter reads the X-Correlation-ID header.
3. It validates the incoming value.
4. It reuses the value or generates a UUID.
5. It stores the ID in MDC.
6. It adds the ID to the response header.
7. It logs request method and URI.
8. It executes the remaining filter chain.
9. It logs response status and execution duration.
10. It removes the MDC value in a finally block.

## 6. Request Logging Fields

| Field | Description |
|---|---|
| Method | HTTP method |
| URI | Requested endpoint |
| Status | HTTP response status |
| Duration | Request processing time |
| Correlation ID | Request identifier |

The implementation logs request metadata, not the full request or response body.

## 7. Verification

### Client-provided correlation ID

Request header:

`X-Correlation-ID: INSURANCE-REQ-001`

Expected response header:

`X-Correlation-ID: INSURANCE-REQ-001`

### Missing correlation ID

The application generates a UUID and returns it in the response.

### Invalid correlation ID

An invalid value is rejected and replaced with a generated UUID.

## 8. MDC Cleanup

Servlet containers reuse request-processing threads.

Therefore, MDC must be cleared after request processing.

The filter uses a finally block to ensure cleanup even when exceptions occur.

## 9. Benefits

- Easier troubleshooting
- Request-level log correlation
- Improved incident investigation
- Better visibility across application components

## 10. Future Enhancements

- Distributed tracing
- Trace and span IDs
- OpenTelemetry integration
- Cross-service correlation