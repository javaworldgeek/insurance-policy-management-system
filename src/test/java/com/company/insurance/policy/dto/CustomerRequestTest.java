
package com.company.insurance.policy.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomerRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    // 1. Verify default constructor and setters
    @Test
    void shouldCreateCustomerRequestUsingDefaultConstructor() {

        CustomerRequest request = new CustomerRequest();

        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john.smith@example.com");
        request.setPhone("9876543210");

        assertEquals("John", request.getFirstName());
        assertEquals("Smith", request.getLastName());
        assertEquals("john.smith@example.com", request.getEmail());
        assertEquals("9876543210", request.getPhone());
    }

    // 2. Verify parameterized constructor
    @Test
    void shouldCreateCustomerRequestUsingParameterizedConstructor() {

        CustomerRequest request = new CustomerRequest(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );

        assertEquals("John", request.getFirstName());
        assertEquals("Smith", request.getLastName());
        assertEquals("john.smith@example.com", request.getEmail());
        assertEquals("9876543210", request.getPhone());
    }

    // 3. Valid request should have no validation errors
    @Test
    void shouldPassValidationForValidRequest() {

        CustomerRequest request = buildValidRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    // 4. First name must not be blank
    @Test
    void shouldRejectBlankFirstName() {

        CustomerRequest request = buildValidRequest();
        request.setFirstName(" ");

        assertHasViolation(
                request,
                "firstName",
                "First name is required"
        );
    }

    // 5. Last name must not be blank
    @Test
    void shouldRejectBlankLastName() {

        CustomerRequest request = buildValidRequest();
        request.setLastName(" ");

        assertHasViolation(
                request,
                "lastName",
                "Last name is required"
        );
    }

    // 6. Email must not be blank
    @Test
    void shouldRejectBlankEmail() {

        CustomerRequest request = buildValidRequest();
        request.setEmail("");

        assertHasViolation(
                request,
                "email",
                "Email is required"
        );
    }

    // 7. Email must have a valid format
    @Test
    void shouldRejectInvalidEmailFormat() {

        CustomerRequest request = buildValidRequest();
        request.setEmail("invalid-email");

        assertHasViolation(
                request,
                "email",
                "Please provide a valid email address"
        );
    }

    // 8. First name must not exceed 100 characters
    @Test
    void shouldRejectFirstNameExceeding100Characters() {

        CustomerRequest request = buildValidRequest();
        request.setFirstName("A".repeat(101));

        assertHasViolation(
                request,
                "firstName",
                "First name cannot exceed 100 characters"
        );
    }

    // 9. Last name must not exceed 100 characters
    @Test
    void shouldRejectLastNameExceeding100Characters() {

        CustomerRequest request = buildValidRequest();
        request.setLastName("B".repeat(101));

        assertHasViolation(
                request,
                "lastName",
                "Last name cannot exceed 100 characters"
        );
    }

    // 10. Email must not exceed 254 characters
    @Test
    void shouldRejectEmailExceeding254Characters() {

        CustomerRequest request = buildValidRequest();

        String longEmail =
                "a".repeat(243) + "@example.com";

        request.setEmail(longEmail);

        assertEquals(255, longEmail.length());

        assertHasViolation(
                request,
                "email",
                "Email cannot exceed 254 characters"
        );
    }

    private CustomerRequest buildValidRequest() {

        return new CustomerRequest(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );
    }

    private void assertHasViolation(
            CustomerRequest request,
            String property,
            String message) {

        boolean violationFound = validator.validate(request)
                .stream()
                .anyMatch(violation ->
                        violation.getPropertyPath().toString().equals(property)
                                && violation.getMessage().equals(message)
                );

        assertTrue(
                violationFound,
                "Expected validation violation for property: " + property
        );
    }
}