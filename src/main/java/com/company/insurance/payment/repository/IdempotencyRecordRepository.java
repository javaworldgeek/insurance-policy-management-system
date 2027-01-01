package com.company.insurance.payment.repository;

import com.company.insurance.payment.entity.IdempotencyRecord;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyRecordRepository
        extends JpaRepository<IdempotencyRecord, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO idempotency_records (
                idempotency_key,
                operation_type,
                request_hash,
                status,
                created_at,
                updated_at
            )
            VALUES (
                :idempotencyKey,
                :operationType,
                :requestHash,
                'PROCESSING',
                CURRENT_TIMESTAMP,
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (operation_type, idempotency_key)
            DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("operationType") String operationType,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT record
            FROM IdempotencyRecord record
            WHERE record.operationType = :operationType
              AND record.idempotencyKey = :idempotencyKey
            """)
    Optional<IdempotencyRecord> findByOperationTypeAndIdempotencyKeyForUpdate(
            @Param("operationType") String operationType,
            @Param("idempotencyKey") String idempotencyKey
    );
}