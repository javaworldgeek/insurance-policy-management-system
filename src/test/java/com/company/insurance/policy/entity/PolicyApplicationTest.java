
package com.company.insurance.policy.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PolicyApplicationTest {

    // 1. Verify @PrePersist lifecycle callback
    @Test
    void shouldInitializeAuditFieldsWhenCreated() {

        PolicyApplication application = new PolicyApplication();

        application.onCreate();

        assertNotNull(application.getCreatedAt());
        assertNotNull(application.getUpdatedAt());

        assertEquals(
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }

    // 2. Verify @PreUpdate lifecycle callback
    @Test
    void shouldUpdateUpdatedAtWhenApplicationIsUpdated()
            throws InterruptedException {

        PolicyApplication application = new PolicyApplication();

        application.onCreate();

        LocalDateTime previousUpdatedAt =
                application.getUpdatedAt();

        Thread.sleep(10);

        application.onUpdate();

        assertNotNull(application.getUpdatedAt());

        assertTrue(
                application.getUpdatedAt().isAfter(previousUpdatedAt),
                "Updated timestamp should be later than the previous timestamp"
        );
    }

    // 3. Verify status history collection initialization
    @Test
    void shouldInitializeStatusHistoryAsEmptyList() {

        PolicyApplication application = new PolicyApplication();

        assertNotNull(application.getStatusHistory());
        assertTrue(application.getStatusHistory().isEmpty());
    }
}