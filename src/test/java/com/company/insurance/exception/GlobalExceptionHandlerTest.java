
package com.company.insurance.exception;

import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.exception.ProductEligibilityException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler globalExceptionHandler;

    @BeforeEach
    void setUp() {
        globalExceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturn404WhenCustomerNotFound() {

        CustomerNotFoundException exception =
                mock(CustomerNotFoundException.class);

        when(exception.getMessage()).thenReturn("Customer not found");

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleResourceNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());

        ApiErrorResponse body = response.getBody();

        assertEquals(404, body.status());
        assertEquals("NOT_FOUND", body.error());
        assertEquals("Customer not found", body.message());
        assertTrue(body.details().isEmpty());
        assertNotNull(body.timestamp());
    }

    @Test
    void shouldReturn404WhenInsuranceProductNotFound() {

        InsuranceProductNotFoundException exception =
                mock(InsuranceProductNotFoundException.class);

        when(exception.getMessage())
                .thenReturn("Insurance product not found");

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleResourceNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());

        assertEquals(404, response.getBody().status());
        assertEquals("NOT_FOUND", response.getBody().error());
        assertEquals(
                "Insurance product not found",
                response.getBody().message()
        );
        assertTrue(response.getBody().details().isEmpty());
    }

    @Test
    void shouldReturn404WhenPolicyApplicationNotFound() {

        PolicyApplicationNotFoundException exception =
                mock(PolicyApplicationNotFoundException.class);

        when(exception.getMessage())
                .thenReturn("Policy application not found");

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleResourceNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());

        assertEquals(404, response.getBody().status());
        assertEquals("NOT_FOUND", response.getBody().error());
        assertEquals(
                "Policy application not found",
                response.getBody().message()
        );
        assertTrue(response.getBody().details().isEmpty());
    }

    @Test
    void shouldReturn400WhenValidationFails() {

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        BindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "customerRequest");

        bindingResult.addError(
                new FieldError(
                        "customerRequest",
                        "firstName",
                        "must not be blank"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "customerRequest",
                        "email",
                        "must be a valid email"
                )
        );

        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleValidationException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        ApiErrorResponse body = response.getBody();

        assertEquals(400, body.status());
        assertEquals("BAD_REQUEST", body.error());
        assertEquals("Validation failed", body.message());
        assertNotNull(body.timestamp());

        assertEquals(2, body.details().size());
        assertTrue(body.details().contains(
                "firstName: must not be blank"
        ));
        assertTrue(body.details().contains(
                "email: must be a valid email"
        ));
    }

    @Test
    void shouldReturn400WhenJsonIsMalformed() {

        HttpMessageNotReadableException exception =
                mock(HttpMessageNotReadableException.class);

        when(exception.getMessage()).thenReturn("Invalid JSON");

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleMalformedJson(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        ApiErrorResponse body = response.getBody();

        assertEquals(400, body.status());
        assertEquals("BAD_REQUEST", body.error());
        assertEquals(
                "Malformed or invalid JSON request body",
                body.message()
        );
        assertTrue(body.details().isEmpty());
        assertNotNull(body.timestamp());
    }

    @Test
    void shouldReturn500WhenUnexpectedExceptionOccurs() {

        Exception exception =
                new RuntimeException("Database connection failed");

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleGlobalException(exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );
        assertNotNull(response.getBody());

        ApiErrorResponse body = response.getBody();

        assertEquals(500, body.status());
        assertEquals("INTERNAL_SERVER_ERROR", body.error());
        assertEquals(
                "An unexpected error occurred. Please contact support.",
                body.message()
        );
        assertTrue(body.details().isEmpty());
        assertNotNull(body.timestamp());
    }

        @Test
        void shouldReturn422WhenProductEligibilityFails() {

        ProductEligibilityException exception =
                new ProductEligibilityException(
                        "Requested coverage is not available for this product"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler.handleProductEligibility(exception);

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertNotNull(response.getBody());

        ApiErrorResponse body = response.getBody();

        assertEquals(422, body.status());
        assertEquals("UNPROCESSABLE_ENTITY", body.error());
        assertEquals(
                "Requested coverage is not available for this product",
                body.message()
        );
        assertTrue(body.details().isEmpty());
        assertNotNull(body.timestamp());
}
}