
# Mockito Testing in Spring Boot

## 1. Introduction

Mockito is a Java mocking framework used to create mock objects for unit testing.

In the Insurance Policy Management System, Mockito is used to isolate service classes from their dependencies.

For example, CustomerService depends on CustomerRepository and MeterRegistry.

Instead of connecting to PostgreSQL during a service unit test, Mockito provides simulated dependencies.

## 2. Why Mockito?

Mockito helps developers:

- Isolate the class under test.
- Avoid unnecessary database connections.
- Simulate successful and failed operations.
- Verify interactions between objects.
- Test exception scenarios.
- Write faster and more predictable unit tests.

## 3. Important Mockito Annotations

| Annotation | Purpose |
|---|---|
| @Mock | Creates a mock dependency |
| @InjectMocks | Injects mocks into the class under test |
| @Captor | Creates an ArgumentCaptor |
| @Spy | Creates a partial mock of an object |

## 4. Initializing Mockito

Mockito can be initialized using the MockitoExtension.

Example:

```java
@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {
}
```

This enables Mockito annotations within the test class.

## 5. Creating Mock Objects

A mock object simulates the behavior of a real dependency.

Example:

```java
@Mock
private CustomerRepository customerRepository;
```

This creates a simulated CustomerRepository.

The test does not need an actual PostgreSQL connection.

## 6. Injecting Mock Dependencies

The @InjectMocks annotation creates the class under test and injects its mock dependencies.

Example:

```java
@InjectMocks
private CustomerService customerService;
```

Mockito attempts to inject the available mocks into CustomerService.

In our actual CustomerServiceTest, the service is manually constructed because its constructor also initializes a Micrometer counter.

## 7. Stubbing Methods

Stubbing means defining how a mock object should behave when a method is called.

Example:

```java
when(customerRepository.findById(customerId))
        .thenReturn(Optional.of(customer));
```

This tells Mockito to return the specified customer when findById() receives the given ID.

## 8. Testing Exception Scenarios

Mockito can simulate exceptions.

Example:

```java
when(customerRepository.findById(customerId))
        .thenReturn(Optional.empty());

assertThrows(
        CustomerNotFoundException.class,
        () -> customerService.getCustomerById(customerId)
);
```

This verifies that CustomerService throws the expected exception when a customer does not exist.

## 9. Verifying Method Calls

Mockito provides verify() to check whether a dependency method was invoked.

Example:

```java
verify(customerRepository).save(any(Customer.class));
```

This verifies that the service called the repository's save() method.

We can also verify invocation counts:

```java
verify(counter, times(1)).increment();
```

This is useful for validating that a metric increments exactly once after a successful customer creation.

## 10. ArgumentCaptor

ArgumentCaptor captures the arguments passed to mocked methods.

Example:

```java
ArgumentCaptor<Customer> captor =
        ArgumentCaptor.forClass(Customer.class);

verify(customerRepository).save(captor.capture());

Customer savedCustomer = captor.getValue();

assertEquals("John", savedCustomer.getFirstName());
assertEquals("Smith", savedCustomer.getLastName());
```

This allows us to validate the entity constructed by the service before persistence.

## 11. Mockito in CustomerServiceTest

Our CustomerServiceTest validates:

- Successful customer creation.
- Mapping CustomerRequest into Customer entity.
- Metric increment after successful creation.
- No metric increment when customer creation fails.
- Retrieving a customer by ID.
- Handling CustomerNotFoundException.
- Retrieving all customers.
- Returning an empty customer list.

The repository and metric dependencies are mocked.

The service business logic is executed for real.

## 12. Testing Service Dependencies

Mockito is also used in:

- Customer360ServiceTest
- InsuranceProductServiceTest
- PolicyApplicationServiceTest
- PolicyServiceTest

These tests validate service behavior without requiring actual database operations.

## 13. Running Mockito Tests

Run the customer service test:

```powershell
mvn -Dtest=CustomerServiceTest test
```

Run the policy service test:

```powershell
mvn -Dtest=PolicyServiceTest test
```

Run all automated tests:

```powershell
mvn test
```

## 14. Best Practices

- Mock external dependencies rather than the class under test.
- Avoid excessive mocking.
- Test meaningful interactions.
- Verify important side effects.
- Use ArgumentCaptor when argument inspection is necessary.
- Test both successful and exceptional scenarios.
- Keep each test focused on one behavior.

## 15. Conclusion

Mockito helps isolate service-layer business logic from external dependencies.

Combined with JUnit 5, it provides a reliable foundation for unit testing the Insurance Policy Management System.