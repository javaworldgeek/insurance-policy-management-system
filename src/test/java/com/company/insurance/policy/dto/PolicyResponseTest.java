
package com.company.insurance.policy.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PolicyResponseTest {

    // 1. Verify default constructor
    @Test
    void shouldCreatePolicyResponseUsingDefaultConstructor() {

        PolicyResponse response = new PolicyResponse();

        assertNotNull(response);
        assertNull(response.getId());
        assertNull(response.getPolicyNumber());
        assertNull(response.getCustomerId());
        assertNull(response.getProductId());
        assertNull(response.getProductName());
        assertNull(response.getStartDate());
        assertNull(response.getEndDate());
        assertNull(response.getPremium());
        assertNull(response.getStatus());
        assertNull(response.getCreatedAt());
        assertNull(response.getUpdatedAt());
    }

    // 2. Verify parameterized constructor and getters
    @Test
    void shouldCreatePolicyResponseUsingParameterizedConstructor() {

        UUID id = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        String policyNumber = "POL-2026-001";
        String productName = "Health Insurance";

        LocalDate startDate = LocalDate.of(2026, 12, 1);
        LocalDate endDate = LocalDate.of(2027, 11, 30);

        BigDecimal premium = new BigDecimal("15000.50");
        String status = "ACTIVE";

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 1, 10, 0);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 12, 2, 11, 0);

        PolicyResponse response = new PolicyResponse(
                id,
                policyNumber,
                customerId,
                productId,
                productName,
                startDate,
                endDate,
                premium,
                status,
                createdAt,
                updatedAt
        );

        assertEquals(id, response.getId());
        assertEquals(policyNumber, response.getPolicyNumber());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(productId, response.getProductId());
        assertEquals(productName, response.getProductName());
        assertEquals(startDate, response.getStartDate());
        assertEquals(endDate, response.getEndDate());
        assertEquals(premium, response.getPremium());
        assertEquals(status, response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
    }

    // 3. Verify all setters and getters
    @Test
    void shouldUpdatePolicyResponseUsingSetters() {

        UUID id = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        LocalDate startDate = LocalDate.of(2026, 12, 1);
        LocalDate endDate = LocalDate.of(2027, 11, 30);

        BigDecimal premium = new BigDecimal("25000.75");

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 1, 9, 0);

        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 12, 5, 14, 30);

        PolicyResponse response = new PolicyResponse();

        response.setId(id);
        response.setPolicyNumber("POL-2026-002");
        response.setCustomerId(customerId);
        response.setProductId(productId);
        response.setProductName("Motor Insurance");
        response.setStartDate(startDate);
        response.setEndDate(endDate);
        response.setPremium(premium);
        response.setStatus("RENEWED");
        response.setCreatedAt(createdAt);
        response.setUpdatedAt(updatedAt);

        assertEquals(id, response.getId());
        assertEquals("POL-2026-002", response.getPolicyNumber());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(productId, response.getProductId());
        assertEquals("Motor Insurance", response.getProductName());
        assertEquals(startDate, response.getStartDate());
        assertEquals(endDate, response.getEndDate());
        assertEquals(premium, response.getPremium());
        assertEquals("RENEWED", response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
    }
}