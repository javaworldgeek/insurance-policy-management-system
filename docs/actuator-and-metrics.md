
# Actuator and Metrics

## 1. Overview

Spring Boot Actuator provides application monitoring and management endpoints.

Micrometer provides the instrumentation API used to collect application metrics.

## 2. Enabled Endpoints

The application exposes:

| Endpoint | Purpose |
|---|---|
| `/actuator/health` | Application health |
| `/actuator/info` | Application information |
| `/actuator/metrics` | Available application metrics |

Health details are configured as hidden.

## 3. Health Monitoring

Endpoint:

`GET /actuator/health`

Verification result:

`{"groups":["liveness","readiness"],"status":"UP"}`

The application reported a healthy status during verification.

## 4. Application Information

Endpoint:

`GET /actuator/info`

Configured information:

- Application name
- Description
- Version

## 5. Technical Metrics

### HTTP Metrics

Endpoint:

`/actuator/metrics/http.server.requests`

Provides measurements such as:

- Request count
- Total request processing time
- Maximum request processing time
- HTTP method
- Response status
- Outcome

### JVM Metrics

Example:

`/actuator/metrics/jvm.memory.used`

Provides information about JVM memory consumption.

### Process Metrics

Example:

`/actuator/metrics/process.uptime`

Provides application process uptime.

### Database Connection Pool Metrics

Examples:

`/actuator/metrics/hikaricp.connections.active`

`/actuator/metrics/hikaricp.connections.idle`

These metrics help monitor database connection pool utilization.

## 6. Custom Business Metric

The application implements a Micrometer counter in CustomerService.

Metric name:

`insurance.customers.created`

Tag:

`module=customer`

The counter increments after a customer is successfully saved.

Endpoint:

`/actuator/metrics/insurance.customers.created`

Example response:

```json
{
  "availableTags": [
    {
      "tag": "module",
      "values": ["customer"]
    }
  ],
  "measurements": [
    {
      "statistic": "COUNT",
      "value": 1.0
    }
  ],
  "name": "insurance.customers.created"
}
```

The counter is maintained in application memory and resets when the application restarts.

## 7. Production Security

Before production deployment:

- Restrict access to Actuator endpoints.
- Use authentication and authorization.
- Expose only required endpoints.
- Keep management endpoints on an internal network where possible.
- Avoid exposing sensitive environment information.

## 8. Future Enhancements

- Prometheus metrics export
- Grafana dashboards
- Alerting rules
- Custom policy and application metrics
- Distributed tracing