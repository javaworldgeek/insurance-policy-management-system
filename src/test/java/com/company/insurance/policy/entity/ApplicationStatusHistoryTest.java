
package com.company.insurance.policy.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationStatusHistoryTest {

    // 1. Test all getters and setters
    @Test
    void shouldSetAndGetAllFields() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        UUID id = UUID.randomUUID();
        PolicyApplication application =
                new PolicyApplication();

        LocalDateTime changedAt = LocalDateTime.now();
        LocalDateTime createdAt = changedAt.minusMinutes(5);
        LocalDateTime updatedAt = changedAt.minusMinutes(2);

        history.setId(id);
        history.setApplication(application);
        history.setPreviousStatus("DRAFT");
        history.setNewStatus("SUBMITTED");
        history.setChangedAt(changedAt);
        history.setRemarks("Application submitted");
        history.setCreatedAt(createdAt);
        history.setUpdatedAt(updatedAt);

        assertAll(
                () -> assertEquals(id, history.getId()),
                () -> assertSame(application, history.getApplication()),
                () -> assertEquals("DRAFT", history.getPreviousStatus()),
                () -> assertEquals("SUBMITTED", history.getNewStatus()),
                () -> assertEquals(changedAt, history.getChangedAt()),
                () -> assertEquals(
                        "Application submitted",
                        history.getRemarks()
                ),
                () -> assertEquals(createdAt, history.getCreatedAt()),
                () -> assertEquals(updatedAt, history.getUpdatedAt())
        );
    }

    // 2. Test @PrePersist when changedAt is null
    @Test
    void shouldInitializeTimestampsWhenChangedAtIsNull() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        LocalDateTime beforeCreate = LocalDateTime.now();

        history.onCreate();

        LocalDateTime afterCreate = LocalDateTime.now();

        assertNotNull(history.getCreatedAt());
        assertNotNull(history.getUpdatedAt());
        assertNotNull(history.getChangedAt());

        assertFalse(history.getCreatedAt().isBefore(beforeCreate));
        assertFalse(history.getCreatedAt().isAfter(afterCreate));

        assertEquals(history.getCreatedAt(), history.getUpdatedAt());
        assertEquals(history.getCreatedAt(), history.getChangedAt());
    }

    // 3. Test @PrePersist when changedAt is already provided
    @Test
    void shouldPreserveChangedAtWhenAlreadyProvided() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        LocalDateTime existingChangedAt =
                LocalDateTime.now().minusDays(1);

        history.setChangedAt(existingChangedAt);

        history.onCreate();

        assertEquals(existingChangedAt, history.getChangedAt());

        assertNotNull(history.getCreatedAt());
        assertNotNull(history.getUpdatedAt());

        assertEquals(history.getCreatedAt(), history.getUpdatedAt());
        assertTrue(history.getCreatedAt().isAfter(existingChangedAt));
    }

    // 4. Test @PreUpdate callback
    @Test
    void shouldUpdateUpdatedAtWhenEntityIsUpdated() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        LocalDateTime previousUpdatedAt =
                LocalDateTime.now().minusDays(1);

        history.setUpdatedAt(previousUpdatedAt);

        history.onUpdate();

        assertNotNull(history.getUpdatedAt());
        assertTrue(history.getUpdatedAt().isAfter(previousUpdatedAt));
    }
}