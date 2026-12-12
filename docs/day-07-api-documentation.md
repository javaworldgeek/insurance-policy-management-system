
# Day 07 – API Documentation and Global Exception Handling

## 1. Objective

The objective of Day 07 was to enhance the Insurance Policy Management System with:

- Swagger / OpenAPI documentation
- Standardized API response documentation
- Global exception handling
- Request validation
- API testing using Swagger UI
- Consistent HTTP status codes

## 2. Technology Used

- Java
- Spring Boot
- Spring Web
- Spring Validation
- Springdoc OpenAPI
- Swagger UI
- PostgreSQL
- Maven

## 3. API Endpoints

### 3.1 Customer Management APIs

Base URL: `/api/v1/customers`

| Method | Endpoint | Description | Status |
|---|---|---|---|
| POST | /api/v1/customers | Create customer | 201 |
| GET | /api/v1/customers | Get all customers | 200 |
| GET | /api/v1/customers/{id} | Get customer by ID | 200 |
| GET | /api/v1/customers/{id}/360 | Get Customer 360 view | 200 |

### 3.2 Insurance Product APIs

Base URL: `/api/v1/products`

| Method | Endpoint | Description | Status |
|---|---|---|---|
| GET | /api/v1/products | Get all products | 200 |
| GET | /api/v1/products/{id} | Get product by ID | 200 |
| GET | /api/v1/products/active | Get active products | 200 |

### 3.3 Policy Application APIs

Base URL: `/api/v1/applications`

| Method | Endpoint | Description | Status |
|---|---|---|---|
| GET | /api/v1/applications | Get all applications | 200 |
| GET | /api/v1/applications/{id} | Get application by ID | 200 |
| GET | /api/v1/applications/customer/{customerId} | Get applications by customer | 200 |
| GET | /api/v1/applications/status/{status} | Get applications by status | 200 |

## 4. Swagger / OpenAPI Configuration

Swagger UI provides interactive API documentation.

OpenAPI documentation endpoint:

`/v3/api-docs`

Swagger UI:

`/swagger-ui/index.html`

API information:

- Application: Insurance Policy Management System
- Version: 1.0.0
- OpenAPI version: 3.1

Controller documentation uses annotations such as:

- @Tag
- @Operation
- @ApiResponses
- @ApiResponse
- @Parameter
- @Schema

These annotations describe API operations, parameters, response codes and examples.

## 5. Global Exception Handling

A centralized GlobalExceptionHandler was implemented using:

`@RestControllerAdvice`

Custom exceptions handled:

- CustomerNotFoundException
- InsuranceProductNotFoundException
- PolicyApplicationNotFoundException

The exception handler provides consistent error responses without repeating exception-handling logic in every controller.

### Example: Resource Not Found

HTTP Status: 404

```json
{
  "timestamp": "2026-12-11T23:09:17",
  "status": 404,
  "error": "NOT_FOUND",
  "message": "Customer not found",
  "details": []
}
```

## 6. Request Validation

CustomerRequest was enhanced with validation constraints.

Validation examples:

- First name is required.
- Last name is required.
- Email must be valid.

Invalid requests return HTTP 400.

Example validation response:

```json
{
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Validation failed",
  "details": [
    "firstName: First name is required",
    "lastName: Last name is required",
    "email: Please provide a valid email address"
  ]
}
```

## 7. API Testing Results

All 11 endpoints were tested through Swagger UI.

### Customer APIs

- Customer creation – Passed
- Get customer by ID – Passed
- Get all customers – Passed
- Customer 360 view – Passed
- Invalid customer ID – 404 verified
- Invalid customer request – 400 verified

### Insurance Product APIs

- Get all products – Passed
- Get product by ID – Passed
- Get active products – Passed
- Invalid product ID – 404 verified

### Policy Application APIs

- Get all applications – Passed
- Get application by ID – Passed
- Invalid application ID – 404 verified
- Get applications by customer – Passed
- Get applications by status ISSUED – Passed
- Get applications by status UNDER_REVIEW – Passed
- Non-existing customer application lookup – Empty list returned successfully

## 8. Important Design Decisions

1. Centralized exception handling avoids duplicate error-handling logic.
2. Custom exceptions improve readability and maintainability.
3. DTO validation protects API inputs.
4. Swagger makes API testing and documentation easier.
5. HTTP status codes communicate API outcomes consistently.
6. Empty collections are returned when no matching applications exist.

## 9. Day 07 Outcome

Successfully implemented and tested:

- 11 API endpoints
- Swagger / OpenAPI documentation
- Global exception handling
- Customer request validation
- Standardized error responses
- Customer 360 API

## 10. Next Steps

Potential improvements for subsequent development:

- Pagination and sorting
- Dynamic filtering
- API versioning strategy
- Automated integration testing
- Improved API response standards