package com.company.insurance.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Standard error response returned when an API request fails.")
public record ApiErrorResponse(

        @Schema(description = "Timestamp when the error occurred.", example = "2027-01-01T10:30:00")
        LocalDateTime timestamp,

        @Schema(description = "HTTP status code.", example = "400")
        int status,

        @Schema(description = "HTTP error category.", example = "BAD_REQUEST")
        String error,

        @Schema(description = "Human-readable explanation of the error.", example = "Request validation failed")
        String message,

        @Schema(description = "Detailed validation or processing errors, when available.", example = "[\"Email is required\", \"First name is required\"]")
        List<String> details

) {
}