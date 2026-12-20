
package com.company.insurance.exception;

import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.exception.InactiveInsuranceProductException;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.exception.ProductEligibilityException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 1. Resource Not Found Exceptions
    @ExceptionHandler({
            CustomerNotFoundException.class,
            InsuranceProductNotFoundException.class,
            PolicyApplicationNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
            Exception exception) {

        log.warn("Resource not found: {}", exception.getMessage());

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "NOT_FOUND",
                exception.getMessage(),
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    // 2. Bean Validation Errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException exception) {

        List<String> validationErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": "
                        + error.getDefaultMessage())
                .toList();

        log.warn("Request validation failed: {}", validationErrors);

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "BAD_REQUEST",
                "Validation failed",
                validationErrors
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    // 3. Malformed JSON Request
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedJson(
            HttpMessageNotReadableException exception) {

        log.warn("Malformed or unreadable JSON request body: {}",
                exception.getMessage());

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "BAD_REQUEST",
                "Malformed or invalid JSON request body",
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    // 4. Unexpected Application Exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGlobalException(
            Exception exception) {

        log.error("Unexpected application error occurred", exception);

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred. Please contact support.",
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse);
    }

    // 4. Inactive Insurance Product
        @ExceptionHandler(InactiveInsuranceProductException.class)
        public ResponseEntity<ApiErrorResponse> handleInactiveProduct(
                InactiveInsuranceProductException exception) {

        log.warn("Inactive insurance product: {}", exception.getMessage());

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                "UNPROCESSABLE_ENTITY",
                exception.getMessage(),
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorResponse);
        }

        // Product Eligibility Business Exceptions
        @ExceptionHandler(ProductEligibilityException.class)
        public ResponseEntity<ApiErrorResponse> handleProductEligibilityException(
                ProductEligibilityException exception) {

        log.warn("Product eligibility validation failed: {}",
                exception.getMessage());

        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                "UNPROCESSABLE_ENTITY",
                exception.getMessage(),
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorResponse);
        }
}