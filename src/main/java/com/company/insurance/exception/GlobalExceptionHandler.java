
package com.company.insurance.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

        // 1. Customer Not Found
        @ExceptionHandler(CustomerNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handleCustomerNotFound(
                        CustomerNotFoundException exception) {

                ApiErrorResponse errorResponse = new ApiErrorResponse(
                                LocalDateTime.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "NOT_FOUND",
                                exception.getMessage(),
                                List.of());

                return ResponseEntity
                                .status(HttpStatus.NOT_FOUND)
                                .body(errorResponse);
        }

        // 2. Insurance Product Not Found
        @ExceptionHandler(InsuranceProductNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handleInsuranceProductNotFound(
                        InsuranceProductNotFoundException exception) {

                ApiErrorResponse errorResponse = new ApiErrorResponse(
                                LocalDateTime.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "NOT_FOUND",
                                exception.getMessage(),
                                List.of());

                return ResponseEntity
                                .status(HttpStatus.NOT_FOUND)
                                .body(errorResponse);
        }

        // 3. Policy Application Not Found
        @ExceptionHandler(PolicyApplicationNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handlePolicyApplicationNotFound(
                        PolicyApplicationNotFoundException exception) {

                ApiErrorResponse errorResponse = new ApiErrorResponse(
                                LocalDateTime.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "NOT_FOUND",
                                exception.getMessage(),
                                List.of());

                return ResponseEntity
                                .status(HttpStatus.NOT_FOUND)
                                .body(errorResponse);
        }

        // 4. Validation Errors
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleValidationException(
                        MethodArgumentNotValidException exception) {

                List<String> validationErrors = exception.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .map(error -> error.getField() + ": " +
                                                error.getDefaultMessage())
                                .toList();

                ApiErrorResponse errorResponse = new ApiErrorResponse(
                                LocalDateTime.now(),
                                HttpStatus.BAD_REQUEST.value(),
                                "BAD_REQUEST",
                                "Validation failed",
                                validationErrors);

                return ResponseEntity
                                .status(HttpStatus.BAD_REQUEST)
                                .body(errorResponse);
        }
}