package com.company.insurance.payment.service;

import com.company.insurance.payment.entity.IdempotencyRecord;
import com.company.insurance.payment.entity.IdempotencyStatus;
import com.company.insurance.payment.repository.IdempotencyRecordRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(
            IdempotencyRecordRepository repository,
            ObjectMapper objectMapper) {

        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T execute(
            String operationType,
            String idempotencyKey,
            Object request,
            Class<T> responseType,
            java.util.function.Supplier<T> businessOperation) {

        validateInput(operationType, idempotencyKey);

        String requestHash = calculateRequestHash(request);

        int inserted = repository.insertIfAbsent(
                operationType,
                idempotencyKey,
                requestHash
        );

        IdempotencyRecord record =
                repository.findByOperationTypeAndIdempotencyKeyForUpdate(
                        operationType,
                        idempotencyKey
                ).orElseThrow(() -> new IllegalStateException(
                        "Idempotency record was not available after registration"
                ));

        if (inserted == 0) {
            validateExistingRequest(record, requestHash);

            if (record.getStatus() == IdempotencyStatus.COMPLETED) {
                return replayResponse(record, responseType);
            }

            if (record.getStatus() == IdempotencyStatus.PROCESSING) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An operation with this idempotency key is processing"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This idempotency key belongs to a failed operation"
            );
        }

        T response = businessOperation.get();

        completeRecord(record, response);

        repository.saveAndFlush(record);

        return response;
    }

    private void validateInput(
            String operationType,
            String idempotencyKey) {

        if (operationType == null
                || operationType.isBlank()
                || operationType.length() > 50) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid idempotency operation type"
            );
        }

        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 100 characters"
            );
        }
    }

    private String calculateRequestHash(Object request) {

        try {
            byte[] requestBytes =
                    objectMapper.writeValueAsBytes(request);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(requestBytes)
            );

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to calculate request fingerprint",
                    exception
            );
        }
    }

    private void validateExistingRequest(
            IdempotencyRecord record,
            String requestHash) {

        if (!MessageDigest.isEqual(
                record.getRequestHash().trim()
                        .getBytes(StandardCharsets.UTF_8),
                requestHash.getBytes(StandardCharsets.UTF_8))) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Idempotency key was already used with a different request"
            );
        }
    }

    private <T> T replayResponse(
            IdempotencyRecord record,
            Class<T> responseType) {

        try {
            return objectMapper.convertValue(
                    record.getResponseBody(),
                    responseType
            );

        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Unable to reconstruct the original idempotent response",
                    exception
            );
        }
    }

    private void completeRecord(
            IdempotencyRecord record,
            Object response) {

        try {
            Map<String, Object> responseBody =
                    objectMapper.convertValue(
                            response,
                            new TypeReference<>() {}
                    );

            record.setStatus(IdempotencyStatus.COMPLETED);
            record.setResponseBody(responseBody);

            Object resourceId = responseBody.get("id");

            if (resourceId != null) {
                record.setResourceId(
                        UUID.fromString(resourceId.toString())
                );
            }

            record.setResponseStatus(
                    HttpStatus.CREATED.value()
            );

        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Unable to persist idempotent response",
                    exception
            );
        }
    }
}