
package com.company.insurance.policy.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PolicyTest {

    // 1. Verify audit fields during creation
    @Test
    void shouldInitializeAuditFieldsWhenCreated() {

        Policy policy = new Policy();

        policy.onCreate();

        assertNotNull(policy.getCreatedAt());
        assertNotNull(policy.getUpdatedAt());

        assertEquals(
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }

    // 2. Verify updatedAt during modification
    @Test
    void shouldUpdateUpdatedAtWhenPolicyIsUpdated()
            throws InterruptedException {

        Policy policy = new Policy();

        policy.onCreate();

        LocalDateTime previousUpdatedAt =
                policy.getUpdatedAt();

        Thread.sleep(10);

        policy.onUpdate();

        assertNotNull(policy.getUpdatedAt());

        assertTrue(
                policy.getUpdatedAt().isAfter(previousUpdatedAt),
                "Updated timestamp should be later than the previous timestamp"
        );
    }
}