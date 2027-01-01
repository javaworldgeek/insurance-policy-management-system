
package com.company.insurance.policy.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InsuranceProductResponseTest {

    // 1. Test parameterized constructor
    @Test
    void shouldCreateInsuranceProductResponseUsingParameterizedConstructor() {

        UUID id = UUID.randomUUID();
        BigDecimal premiumRate = new BigDecimal("0.012500");
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusMinutes(5);

        InsuranceProductResponse response =
                new InsuranceProductResponse(
                        id,
                        "AUTO-001",
                        "Comprehensive Motor Insurance",
                        premiumRate,
                        true,
                        createdAt,
                        updatedAt
                );

        assertEquals(id, response.getId());
        assertEquals("AUTO-001", response.getProductCode());
        assertEquals(
                "Comprehensive Motor Insurance",
                response.getProductName()
        );
        assertEquals(premiumRate, response.getPremiumRate());
        assertTrue(response.getActive());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
    }

    // 2. Test default constructor
    @Test
    void shouldCreateInsuranceProductResponseUsingDefaultConstructor() {

        InsuranceProductResponse response =
                new InsuranceProductResponse();

        assertNotNull(response);
        assertNull(response.getId());
        assertNull(response.getProductCode());
        assertNull(response.getProductName());
        assertNull(response.getActive());
        assertNull(response.getCreatedAt());
        assertNull(response.getUpdatedAt());
    }

    // 3. Test setters and getters
    @Test
    void shouldSetAndGetAllInsuranceProductResponseFields() {

        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusMinutes(10);

        InsuranceProductResponse response =
                new InsuranceProductResponse();

        response.setId(id);
        response.setProductCode("HEALTH-001");
        response.setProductName("Family Health Insurance");
        response.setActive(true);
        response.setCreatedAt(createdAt);
        response.setUpdatedAt(updatedAt);

        assertAll(
                () -> assertEquals(id, response.getId()),
                () -> assertEquals(
                        "HEALTH-001",
                        response.getProductCode()
                ),
                () -> assertEquals(
                        "Family Health Insurance",
                        response.getProductName()
                ),
                () -> assertTrue(response.getActive()),
                () -> assertEquals(createdAt, response.getCreatedAt()),
                () -> assertEquals(updatedAt, response.getUpdatedAt())
        );
    }

    // 4. Test inactive insurance product
    @Test
    void shouldSupportInactiveInsuranceProduct() {

        InsuranceProductResponse response =
                new InsuranceProductResponse();

        response.setActive(false);

        assertFalse(response.getActive());
    }

    // 5. Test nullable active field
    @Test
    void shouldAllowNullActiveValue() {

        InsuranceProductResponse response =
                new InsuranceProductResponse();

        response.setActive(null);

        assertNull(response.getActive());
    }
}