package com.company.insurance.payment.service;

import com.company.insurance.payment.entity.IdempotencyRecord;
import com.company.insurance.payment.entity.IdempotencyStatus;
import com.company.insurance.payment.repository.IdempotencyRecordRepository;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    private static final String OPERATION = "MANUAL_PAYMENT";
    private static final String KEY = "payment-request-001";

    @Mock
    private IdempotencyRecordRepository repository;

    private ObjectMapper objectMapper;
    private IdempotencyService service;

    private TestRequest request;
    private TestResponse response;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new IdempotencyService(repository, objectMapper);

        request = new TestRequest("POLICY-001", 5000);
        response = new TestResponse(
                UUID.randomUUID(), "PAY-001", 5000);
    }

    @Test
    void shouldExecuteBusinessOperationAndStoreResponseForNewKey() {

        IdempotencyRecord record = new IdempotencyRecord();

        when(repository.insertIfAbsent(
                eq(OPERATION), eq(KEY), anyString()))
                .thenReturn(1);

        when(repository.findByOperationTypeAndIdempotencyKeyForUpdate(
                OPERATION, KEY))
                .thenReturn(Optional.of(record));

        Supplier<TestResponse> operation = () -> response;

        TestResponse actual = service.execute(
                OPERATION, KEY, request,
                TestResponse.class, operation);

        assertEquals(response, actual);
        assertEquals(IdempotencyStatus.COMPLETED, record.getStatus());
        assertEquals(HttpStatus.CREATED.value(), record.getResponseStatus());
        assertEquals(response.id(), record.getResourceId());
        assertEquals(response.paymentNumber(),
                record.getResponseBody().get("paymentNumber"));

        ArgumentCaptor<String> hashCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(repository).insertIfAbsent(
                eq(OPERATION), eq(KEY), hashCaptor.capture());

        assertEquals(64, hashCaptor.getValue().length());
        verify(repository).saveAndFlush(record);
    }

    @Test
    void shouldReplayCompletedResponseWithoutExecutingBusinessOperation() {

        IdempotencyRecord record = completedRecord();

        when(repository.insertIfAbsent(
                eq(OPERATION), eq(KEY), anyString()))
                .thenReturn(0);

        when(repository.findByOperationTypeAndIdempotencyKeyForUpdate(
                OPERATION, KEY))
                .thenReturn(Optional.of(record));

        Supplier<TestResponse> operation = mock(Supplier.class);

        TestResponse actual = service.execute(
                OPERATION, KEY, request,
                TestResponse.class, operation);

        assertEquals(response, actual);
        verify(operation, never()).get();
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectSameKeyWithDifferentRequest() {

        IdempotencyRecord record = existingRecord(
                IdempotencyStatus.COMPLETED);

        prepareExistingRecord(record);

        // Simulate the same key being reused with a different payload.
        record.setRequestHash("0".repeat(64));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        OPERATION,
                        KEY,
                        request,
                        TestResponse.class,
                        () -> response));

        assertEquals(
                HttpStatus.CONFLICT.value(),
                exception.getStatusCode().value());
    }

    @Test
    void shouldRejectExistingProcessingRecord() {

        IdempotencyRecord record =
                existingRecord(IdempotencyStatus.PROCESSING);

        prepareExistingRecord(record);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        OPERATION, KEY, request,
                        TestResponse.class, () -> response));

        assertEquals(HttpStatus.CONFLICT.value(),
                exception.getStatusCode().value());
    }

    @Test
    void shouldRejectExistingFailedRecord() {

        IdempotencyRecord record =
                existingRecord(IdempotencyStatus.FAILED);

        prepareExistingRecord(record);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        OPERATION, KEY, request,
                        TestResponse.class, () -> response));

        assertEquals(HttpStatus.CONFLICT.value(),
                exception.getStatusCode().value());
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        OPERATION, " ",
                        request, TestResponse.class, () -> response));

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                exception.getStatusCode().value());

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectOversizedIdempotencyKey() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        OPERATION, "K".repeat(101),
                        request, TestResponse.class, () -> response));

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                exception.getStatusCode().value());

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectBlankOperationType() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.execute(
                        " ", KEY,
                        request, TestResponse.class, () -> response));

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                exception.getStatusCode().value());

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectMissingRecordAfterRegistration() {

        when(repository.insertIfAbsent(
                eq(OPERATION), eq(KEY), anyString()))
                .thenReturn(1);

        when(repository.findByOperationTypeAndIdempotencyKeyForUpdate(
                OPERATION, KEY))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.execute(
                        OPERATION, KEY, request,
                        TestResponse.class, () -> response));
    }

    private void prepareExistingRecord(IdempotencyRecord record) {

        String requestHash = calculateExpectedHash(request);
        record.setRequestHash(requestHash);

        when(repository.insertIfAbsent(
                eq(OPERATION), eq(KEY), anyString()))
                .thenReturn(0);

        when(repository.findByOperationTypeAndIdempotencyKeyForUpdate(
                OPERATION, KEY))
                .thenReturn(Optional.of(record));
    }

    private IdempotencyRecord completedRecord() {

        IdempotencyRecord record =
                existingRecord(IdempotencyStatus.COMPLETED);

        record.setRequestHash(calculateExpectedHash(request));

        record.setResponseBody(Map.of(
                "id", response.id().toString(),
                "paymentNumber", response.paymentNumber(),
                "amount", response.amount()
        ));

        record.setResponseStatus(HttpStatus.CREATED.value());

        return record;
    }

    private IdempotencyRecord existingRecord(
            IdempotencyStatus status) {

        IdempotencyRecord record = new IdempotencyRecord();

        record.setOperationType(OPERATION);
        record.setIdempotencyKey(KEY);
        record.setStatus(status);

        return record;
    }

    private String calculateExpectedHash(TestRequest value) {
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(value);

            return java.util.HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(bytes));

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    record TestRequest(String policyNumber, int amount) {}

    record TestResponse(UUID id, String paymentNumber, int amount) {}
}