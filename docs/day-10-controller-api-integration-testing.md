# Day 10 - Controller and API Integration Testing

## 1. Overview

Day 10 introduces controller and API integration testing using Spring Boot Test, MockMvc, and PostgreSQL Testcontainers.

The objective is to validate REST API behavior while using the actual Spring application context, service implementations, repositories, and PostgreSQL database.

These tests verify that different application layers work together correctly when HTTP requests are processed.

## 2. Objectives

- Understand controller integration testing.
- Use `@SpringBootTest` to load the application context.
- Configure MockMvc using `@AutoConfigureMockMvc`.
- Execute HTTP requests without starting an external HTTP server.
- Validate successful API operations.
- Test request validation.
- Verify exception handling.
- Validate HTTP status codes and JSON response structures.

## 3. Controller Integration Test Architecture

The integration test uses the following components:

| Component | Responsibility |
|---|---|
| JUnit 5 | Executes test cases |
| Spring Boot Test | Loads the application context |
| MockMvc | Executes simulated HTTP requests |
| CustomerController | Handles incoming API requests |
| CustomerService | Implements customer operations |
| CustomerRepository | Performs database operations |
| PostgreSQL Testcontainer | Provides the test database |
| GlobalExceptionHandler | Handles application exceptions |
| ObjectMapper | Serializes and deserializes JSON |

## 4. Test Class

The controller integration test is located at:

`src/test/java/com/company/insurance/integration/CustomerControllerIntegrationTest.java`

The test uses:

- `@SpringBootTest`
- `@AutoConfigureMockMvc`
- `@Import(TestcontainersConfiguration.class)`

### 4.1 @SpringBootTest

`@SpringBootTest` loads the Spring application context.

This allows the test to use actual Spring-managed components, including:

- CustomerController
- CustomerService
- CustomerRepository
- GlobalExceptionHandler
- Other required application components

Unlike an isolated controller test, this approach validates the interaction between multiple application layers.

### 4.2 @AutoConfigureMockMvc

`@AutoConfigureMockMvc` configures MockMvc for HTTP request execution.

MockMvc allows the test to execute requests without starting a real external HTTP server.

### 4.3 Testcontainers Configuration

The test imports `TestcontainersConfiguration` to connect the application context to the PostgreSQL container.

The test also configures Hibernate schema creation and cleanup using the `create-drop` setting for its test context.

This keeps the test database separate from the normal development database.

## 5. Customer API Endpoint

The CustomerController uses the following base URL:

`/api/v1/customers`

The controller supports the following endpoints relevant to this integration test:

| HTTP Method | Endpoint | Purpose | Expected Status |
|---|---|---|---|
| POST | `/api/v1/customers` | Create customer | 201 Created |
| GET | `/api/v1/customers/{id}` | Retrieve customer by ID | 200 OK |
| GET | `/api/v1/customers` | Retrieve all customers | 200 OK |

The controller also provides a Customer 360 endpoint, which is outside the five scenarios covered by this integration test.

## 6. Integration Test Scenarios

The `CustomerControllerIntegrationTest` validates five scenarios.

### 6.1 Create Customer

HTTP method: POST

Endpoint:

`/api/v1/customers`

The test submits a valid customer JSON request.

It verifies:

- HTTP status is 201 Created.
- A customer response is returned.
- The customer identifier is generated.
- The response contains the expected customer information.

Example request:

```json
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john.doe@example.com",
  "phone": "9876543210"
}
```

### 6.2 Retrieve Customer by ID

HTTP method: GET

Endpoint:

`/api/v1/customers/{id}`

The test creates a customer and retrieves it using its generated identifier.

It verifies:

- HTTP status is 200 OK.
- The returned customer ID matches the requested ID.
- Customer information is returned correctly.

### 6.3 Retrieve All Customers

HTTP method: GET

Endpoint:

`/api/v1/customers`

The test verifies that the API returns the customer collection.

It checks:

- HTTP status is 200 OK.
- The response contains a JSON collection.
- Persisted customer records are available.

### 6.4 Retrieve Unknown Customer

HTTP method: GET

Endpoint:

`/api/v1/customers/{id}`

The test requests a customer identifier that does not exist.

It verifies:

- HTTP status is 404 Not Found.
- The response contains the structured API error.
- The error indicates that the requested customer was not found.

This validates the interaction between CustomerService and GlobalExceptionHandler.

### 6.5 Invalid Customer Request

HTTP method: POST

Endpoint:

`/api/v1/customers`

The test submits an invalid customer request.

The CustomerRequest DTO uses Bean Validation annotations to validate mandatory fields and email format.

It verifies:

- HTTP status is 400 Bad Request.
- The response message indicates validation failure.
- Validation details are included in the error response.

This ensures invalid requests are rejected before customer creation.

## 7. MockMvc Request Execution

MockMvc executes requests through the Spring MVC infrastructure.

Example POST request:

```java
mockMvc.perform(post("/api/v1/customers")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestJson))
        .andExpect(status().isCreated());
```

Example GET request:

```java
mockMvc.perform(get("/api/v1/customers/" + customerId))
        .andExpect(status().isOk());
```

The tests use response assertions to validate HTTP status codes and JSON response fields.

## 8. JSON Serialization

The test uses Jackson's ObjectMapper to convert Java request objects into JSON.

This allows the test to submit realistic API request payloads.

The response can also be validated using JSON path expressions.

Example:

```java
.andExpect(jsonPath("$.id").exists())
.andExpect(jsonPath("$.email").value(expectedEmail));
```

The assertions verify the actual API response rather than only checking whether the controller method executed.

## 9. Validation and Exception Handling

The integration test validates the application's global exception handling behavior.

The GlobalExceptionHandler handles exceptions such as:

- Resource not found.
- Bean validation failures.
- Malformed JSON requests.
- Unexpected application exceptions.

The structured ApiErrorResponse contains:

- Timestamp.
- HTTP status.
- Error description.
- Message.
- Additional details.

The controller integration tests specifically verify the not-found and validation error scenarios.

## 10. Running Controller Integration Tests

Run only the controller integration test:

```powershell
mvn -Dtest=CustomerControllerIntegrationTest test
```

Run the health endpoint test:

```powershell
mvn -Dtest=HealthControllerTest test
```

Run both tests:

```powershell
mvn -Dtest=CustomerControllerIntegrationTest,HealthControllerTest test
```

Run the complete test suite:

```powershell
mvn clean verify
```

Docker Desktop must be running for the controller integration test because it uses PostgreSQL Testcontainers.

## 11. Benefits

- Validates actual HTTP request processing.
- Tests integration between controller, service, and repository layers.
- Verifies real PostgreSQL persistence.
- Validates request and response JSON.
- Tests HTTP status codes.
- Verifies validation behavior.
- Confirms global exception handling.
- Improves confidence in REST API behavior.

## 12. Conclusion

Day 10 introduced controller and API integration testing using Spring Boot Test, MockMvc, and PostgreSQL Testcontainers.

The tests validate customer creation, customer retrieval, customer listing, missing customer handling, and invalid request validation.

This provides confidence that the REST API, service layer, persistence layer, and exception handling work together correctly.