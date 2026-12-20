
package com.company.insurance.policy.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InsuranceProductTest {

    // 1. Verify default initialization of applications
    @Test
    void shouldInitializeApplicationsAsEmptyList() {

        InsuranceProduct product = new InsuranceProduct();

        assertNotNull(product.getApplications());
        assertTrue(product.getApplications().isEmpty());
    }

    // 2. Verify all fields through getters and setters
    @Test
    void shouldSetAndGetAllFieldsCorrectly() {

        InsuranceProduct product = new InsuranceProduct();

        UUID productId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(2);
        LocalDateTime updatedAt = LocalDateTime.now();
        List<PolicyApplication> applications = new ArrayList<>();

        product.setId(productId);
        product.setProductCode("MOTOR-001");
        product.setProductName("Motor Insurance");
        product.setActive(true);
        product.setCreatedAt(createdAt);
        product.setUpdatedAt(updatedAt);
        product.setApplications(applications);

        assertEquals(productId, product.getId());
        assertEquals("MOTOR-001", product.getProductCode());
        assertEquals("Motor Insurance", product.getProductName());
        assertTrue(product.getActive());
        assertEquals(createdAt, product.getCreatedAt());
        assertEquals(updatedAt, product.getUpdatedAt());
        assertSame(applications, product.getApplications());
    }

    // 3. Verify @PrePersist lifecycle callback
    @Test
    void shouldInitializeAuditTimestampsBeforePersist() {

        InsuranceProduct product = new InsuranceProduct();

        product.onCreate();

        assertNotNull(product.getCreatedAt());
        assertNotNull(product.getUpdatedAt());

        assertEquals(
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    // 4. Verify @PreUpdate lifecycle callback
    @Test
    void shouldUpdateUpdatedAtBeforeUpdate() {

        InsuranceProduct product = new InsuranceProduct();

        LocalDateTime previousUpdatedAt =
                LocalDateTime.now().minusDays(1);

        product.setUpdatedAt(previousUpdatedAt);

        product.onUpdate();

        assertNotNull(product.getUpdatedAt());

        assertTrue(
                product.getUpdatedAt().isAfter(previousUpdatedAt),
                "Updated timestamp should be later than the previous timestamp"
        );
    }
}