
# Unit Testing with JUnit 5

## 1. Introduction

JUnit 5 is a popular Java testing framework used to write and execute automated tests.

In the Insurance Policy Management System, JUnit 5 is used to validate service logic, controller behavior, DTOs, entities, and other application components.

The primary objective of unit testing is to verify that individual components behave as expected.

## 2. Why Unit Testing?

Unit testing helps developers:

- Identify defects early.
- Validate business logic independently.
- Prevent regression issues.
- Improve code quality.
- Make refactoring safer.
- Reduce dependency on manual testing.

## 3. JUnit 5 Architecture

JUnit 5 consists of three major components:

### JUnit Platform

Provides the foundation for launching testing frameworks on the JVM.

### JUnit Jupiter

Provides the programming model and annotations used to write JUnit 5 tests.

### JUnit Vintage

Provides support for running tests written using older JUnit versions.

## 4. Important JUnit 5 Annotations

| Annotation | Purpose |
|---|---|
| @Test | Marks a method as a test |
| @BeforeEach | Executes before every test |
| @AfterEach | Executes after every test |
| @BeforeAll | Executes once before all tests |
| @AfterAll | Executes once after all tests |
| @DisplayName | Defines a readable test name |
| @Disabled | Disables a test |
| @Nested | Groups related tests |
| @ParameterizedTest | Runs a test with multiple inputs |

## 5. Basic Test Structure

A typical unit test follows three steps:

### Arrange

Prepare test data and dependencies.

### Act

Execute the method being tested.

### Assert

Verify the expected result.

Example:

```java
@Test
void shouldReturnExpectedValue() {

    // Arrange
    int firstNumber = 10;
    int secondNumber = 20;

    // Act
    int result = firstNumber + secondNumber;

    // Assert
    assertEquals(30, result);
}
```

## 6. Assertions

JUnit provides assertions to validate test results.

Common assertions:

- assertEquals()
- assertNotEquals()
- assertTrue()
- assertFalse()
- assertNull()
- assertNotNull()
- assertThrows()
- assertAll()

Example:

```java
assertEquals("John", customer.getFirstName());
assertNotNull(customer.getId());
assertTrue(customer.getEmail().contains("@"));
```

## 7. Testing Exceptions

JUnit 5 supports exception testing using assertThrows().

Example from the insurance application:

```java
@Test
void shouldThrowExceptionWhenCustomerDoesNotExist() {

    UUID customerId = UUID.randomUUID();

    when(customerRepository.findById(customerId))
            .thenReturn(Optional.empty());

    assertThrows(
            CustomerNotFoundException.class,
            () -> customerService.getCustomerById(customerId)
    );
}
```

This verifies that the service throws the expected exception when the customer is unavailable.

## 8. Test Lifecycle

JUnit provides lifecycle methods to prepare and clean up test environments.

Example:

```java
@BeforeEach
void setUp() {
    // Initialize test dependencies
}

@AfterEach
void tearDown() {
    // Clean up test resources
}
```

@BeforeEach runs before every test method.

@AfterEach runs after every test method.

## 9. Testing in the Insurance Policy Management System

JUnit 5 is used across several test classes.

Examples:

| Test class | Testing purpose |
|---|---|
| CustomerServiceTest | Customer business logic |
| Customer360ServiceTest | Consolidated customer information |
| PolicyServiceTest | Policy retrieval |
| PolicyApplicationServiceTest | Application retrieval |
| InsuranceProductServiceTest | Insurance product operations |
| CustomerRepositoryTest | Customer persistence |
| PolicyApplicationTest | Entity lifecycle behavior |
| PolicyTest | Policy entity behavior |

## 10. Running JUnit Tests Using Maven

Run all tests:

```powershell
mvn test
```

Run one test class:

```powershell
mvn -Dtest=CustomerServiceTest test
```

Run the complete build and verification lifecycle:

```powershell
mvn clean verify
```

## 11. Best Practices

- Write independent test cases.
- Use descriptive test method names.
- Test both successful and failure scenarios.
- Avoid relying on execution order.
- Keep test data predictable.
- Mock external dependencies when appropriate.
- Assert meaningful outcomes.
- Keep tests maintainable.

## 12. Conclusion

JUnit 5 provides the foundation for automated testing in the Insurance Policy Management System.

It enables developers to validate individual components and helps maintain application quality as new features are introduced.