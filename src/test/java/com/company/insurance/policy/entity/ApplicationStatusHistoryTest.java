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

        history.setId(id);
        history.setApplication(application);
        history.setPreviousStatus("DRAFT");
        history.setNewStatus("SUBMITTED");
        history.setChangedBy("SYSTEM");
        history.setChangedAt(changedAt);
        history.setRemarks("Application submitted");

        assertAll(
                () -> assertEquals(id, history.getId()),
                () -> assertSame(application, history.getApplication()),
                () -> assertEquals("DRAFT", history.getPreviousStatus()),
                () -> assertEquals("SUBMITTED", history.getNewStatus()),
                () -> assertEquals("SYSTEM", history.getChangedBy()),
                () -> assertEquals(changedAt, history.getChangedAt()),
                () -> assertEquals(
                        "Application submitted",
                        history.getRemarks()
                )
        );
    }

    // 2. Test @PrePersist when changedAt is null
    @Test
    void shouldInitializeChangedAtWhenNull() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        LocalDateTime beforeCreate = LocalDateTime.now();

        history.onCreate();

        LocalDateTime afterCreate = LocalDateTime.now();

        assertNotNull(history.getChangedAt());

        assertFalse(history.getChangedAt().isBefore(beforeCreate));
        assertFalse(history.getChangedAt().isAfter(afterCreate));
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
    }

    // 4. Test changedBy can be optional
    @Test
    void shouldAllowNullChangedBy() {

        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        history.setChangedBy(null);

        assertNull(history.getChangedBy());
    }
}