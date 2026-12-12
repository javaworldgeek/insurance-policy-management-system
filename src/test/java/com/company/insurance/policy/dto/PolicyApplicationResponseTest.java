
package com.company.insurance.policy.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PolicyApplicationResponseTest {

    // 1. Test default constructor and all setters/getters
    @Test
    void shouldCreateResponseUsingDefaultConstructorAndSetters() {

        PolicyApplicationResponse response =
                new PolicyApplicationResponse();

        UUID id = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        LocalDate requestedStartDate =
                LocalDate.of(2027, 1, 1);

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 12, 10, 30);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 12, 12, 11, 30);

        response.setId(id);
        response.setApplicationNumber("APP-2026-001");
        response.setCustomerId(customerId);
        response.setCustomerName("John Smith");
        response.setProductId(productId);
        response.setProductName("Comprehensive Motor Insurance");
        response.setStatus("SUBMITTED");
        response.setRequestedStartDate(requestedStartDate);
        response.setCreatedAt(createdAt);
        response.setUpdatedAt(updatedAt);

        assertAll(
                () -> assertEquals(id, response.getId()),
                () -> assertEquals(
                        "APP-2026-001",
                        response.getApplicationNumber()),
                () -> assertEquals(
                        customerId,
                        response.getCustomerId()),
                () -> assertEquals(
                        "John Smith",
                        response.getCustomerName()),
                () -> assertEquals(
                        productId,
                        response.getProductId()),
                () -> assertEquals(
                        "Comprehensive Motor Insurance",
                        response.getProductName()),
                () -> assertEquals(
                        "SUBMITTED",
                        response.getStatus()),
                () -> assertEquals(
                        requestedStartDate,
                        response.getRequestedStartDate()),
                () -> assertEquals(
                        createdAt,
                        response.getCreatedAt()),
                () -> assertEquals(
                        updatedAt,
                        response.getUpdatedAt())
        );
    }

    // 2. Test parameterized constructor
    @Test
    void shouldCreateResponseUsingParameterizedConstructor() {

        UUID id = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        LocalDate requestedStartDate =
                LocalDate.of(2027, 2, 1);

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 12, 9, 0);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 12, 12, 10, 0);

        PolicyApplicationResponse response =
                new PolicyApplicationResponse(
                        id,
                        "APP-2026-002",
                        customerId,
                        "Jane Smith",
                        productId,
                        "Health Insurance",
                        "APPROVED",
                        requestedStartDate,
                        createdAt,
                        updatedAt
                );

        assertAll(
                () -> assertEquals(id, response.getId()),
                () -> assertEquals(
                        "APP-2026-002",
                        response.getApplicationNumber()),
                () -> assertEquals(
                        customerId,
                        response.getCustomerId()),
                () -> assertEquals(
                        "Jane Smith",
                        response.getCustomerName()),
                () -> assertEquals(
                        productId,
                        response.getProductId()),
                () -> assertEquals(
                        "Health Insurance",
                        response.getProductName()),
                () -> assertEquals(
                        "APPROVED",
                        response.getStatus()),
                () -> assertEquals(
                        requestedStartDate,
                        response.getRequestedStartDate()),
                () -> assertEquals(
                        createdAt,
                        response.getCreatedAt()),
                () -> assertEquals(
                        updatedAt,
                        response.getUpdatedAt())
        );
    }
}