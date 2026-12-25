package com.company.insurance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(
    name = "Health",
    description = "Application health and availability endpoints"
)
public class HealthController {

    @GetMapping("/api/health")
    @Operation(
        summary = "Check application health",
        description = """
            Returns the current application availability status.
            This endpoint can be used by monitoring systems and
            deployment infrastructure to verify that the application
            is running and responding to requests.
            """,
        operationId = "checkApplicationHealth",
        tags = {"Health"}
    )
    @ApiResponse(
        responseCode = "200",
        description = "Application is running successfully",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(
                type = "object",
                description = "Application health information",
                example = """
                    {
                      "application": "Insurance Policy Management",
                      "status": "UP",
                      "message": "Application is running successfully"
                    }
                    """
            )
        )
    )
    public Map<String, String> health() {

        return Map.of(
            "application",
            "Insurance Policy Management",

            "status",
            "UP",

            "message",
            "Application is running successfully"
        );
    }
}