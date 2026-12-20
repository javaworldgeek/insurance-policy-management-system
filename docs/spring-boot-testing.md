
# Spring Boot Testing

## 1. Introduction

Spring Boot provides testing support for validating application components at different levels.

In the Insurance Policy Management System, Spring Boot testing is used to validate REST controllers, repositories, application integration, and Spring-managed components.

The project uses:

- Spring Boot Test
- MockMvc
- @WebMvcTest
- @DataJpaTest
- @MockitoBean

## 2. Testing Layers

The application uses different testing strategies depending on the component being tested.

| Layer | Testing approach |
|---|---|
| Service | JUnit 5 and Mockito |
| Controller | @WebMvcTest and MockMvc |
| Repository | @DataJpaTest |
| Full application | @SpringBootTest |
| Entity | JUnit 5 |
| DTO | JUnit 5 |

## 3. @WebMvcTest

@WebMvcTest is used to test Spring MVC controllers.

It loads the MVC testing infrastructure and the selected controller without starting the complete application.

Example:

```java
@WebMvcTest(CustomerController.class)
@Import(GlobalExceptionHandler.class)
class CustomerControllerTest {
}
```

The test uses MockMvc to execute HTTP requests.

## 4. MockMvc

MockMvc allows HTTP requests to be tested without starting an actual web server.

Example:

```java
mockMvc.perform(get("/api/v1/customers"))
        .andExpect(status().isOk());
```

MockMvc supports:

- GET requests
- POST requests
- PUT requests
- DELETE requests
- Request headers
- Request parameters
- JSON request bodies
- HTTP status validation
- JSON response validation

## 5. Testing POST Requests

Example from CustomerControllerTest:

```java
mockMvc.perform(post("/api/v1/customers")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestJson))
        .andExpect(status().isCreated());
```

This verifies that a valid customer creation request returns HTTP 201.

## 6. Testing GET Requests

Example:

```java
mockMvc.perform(get("/api/v1/customers/" + customerId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id")
                .value(customerId.toString()));
```

This validates the HTTP response and returned customer identifier.

## 7. Testing Validation Errors

The controller uses Jakarta Bean Validation.

An invalid request can be tested using:

```java
mockMvc.perform(post("/api/v1/customers")
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidRequestJson))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message")
                .value("Validation failed"));
```

This verifies that invalid customer requests are rejected.

## 8. Testing Exception Handling

The GlobalExceptionHandler is imported into the controller test.

Example:

```java
@Import(GlobalExceptionHandler.class)
```

This enables tests for:

- CustomerNotFoundException
- InsuranceProductNotFoundException
- PolicyApplicationNotFoundException
- MethodArgumentNotValidException
- HttpMessageNotReadableException
- Unexpected application exceptions

## 9. @DataJpaTest

@DataJpaTest is used to test Spring Data JPA repositories.

It configures JPA-related testing components and repository infrastructure.

Example:

```java
@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CustomerRepositoryTest {
}
```

The project uses PostgreSQL rather than replacing the configured database with an embedded test database.

## 10. Repository Testing

CustomerRepositoryTest validates:

- Saving a customer.
- Retrieving a customer by ID.
- Retrieving all customers.
- Deleting a customer.
- Unique email constraint.
- Entity timestamp callbacks.

Repository tests validate actual persistence behavior.

## 11. @SpringBootTest

@SpringBootTest loads the Spring application context for broader integration testing.

It is useful when a test requires multiple Spring-managed components to work together.

Example:

```java
@SpringBootTest
class ApplicationContextTest {
}
```

The annotation is documented here as an available testing strategy; it should only be used where full application-context verification is required.

## 12. Mocking Spring Beans

The project uses @MockitoBean to replace Spring-managed dependencies with Mockito mocks in MVC tests.

Example:

```java
@MockitoBean
private CustomerService customerService;
```

This allows controller behavior to be tested independently of service implementation and database operations.

## 13. Running Spring Boot Tests

Run controller tests:

```powershell
mvn -Dtest=CustomerControllerTest test
```

Run repository tests:

```powershell
mvn -Dtest=CustomerRepositoryTest test
```

Run all tests:

```powershell
mvn test
```

Run complete verification:

```powershell
mvn clean verify
```

## 14. Best Practices

- Use the smallest appropriate Spring test slice.
- Use @WebMvcTest for MVC controller testing.
- Use @DataJpaTest for repository testing.
- Use @SpringBootTest only when full application integration is required.
- Mock service dependencies in controller tests.
- Validate HTTP status codes and response payloads.
- Keep repository tests isolated from existing database data.
- Avoid unnecessary application context startup.

## 15. Conclusion

Spring Boot testing provides different approaches for validating application layers.

The Insurance Policy Management System uses controller slice tests, repository integration tests, and Mockito-based service tests to validate application behavior at multiple levels.