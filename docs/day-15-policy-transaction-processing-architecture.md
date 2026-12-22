# Day 15 – Policy Transaction Processing Architecture

## 1. Introduction

This document describes the application and persistence architecture used to process policy transactions in the Insurance Policy Management System (IPMS).

Day 15 introduces a common transaction-processing approach for:

- Mid-Term Adjustment (MTA)
- Renewal
- Cancellation
- Reinstatement
- Out of Sequence (OOS)

The implementation uses Spring Boot services, Spring Data JPA repositories, and PostgreSQL.

The primary design objectives are transactional consistency, policy-period concurrency protection, and preservation of policy-period state through version snapshots.

## 2. High-Level Architecture

The transaction-processing flow follows this structure:

```text
Client
  |
  v
PolicyController
  |
  | Validated transaction request
  v
PolicyTransactionService
  |
  +---- PolicyRepository
  |
  +---- PolicyPeriodRepository
  |
  +---- PolicyTransactionRepository
  |
  +---- PolicyVersionRepository
  |
  v
PostgreSQL
  |
  +---- policies
  +---- policy_periods
  +---- policy_transactions
  +---- policy_versions
```

### Component responsibilities

| Component | Responsibility |
|---|---|
| PolicyController | Exposes policy transaction REST endpoints and validates incoming request DTOs. |
| PolicyTransactionService | Implements transaction business rules and coordinates persistence. |
| PolicyRepository | Retrieves the policy identity. |
| PolicyPeriodRepository | Retrieves, locks, and updates policy periods. |
| PolicyTransactionRepository | Persists transaction records and performs transaction queries. |
| PolicyVersionRepository | Persists snapshots and retrieves the latest version number. |
| PostgreSQL | Maintains policy data, transaction history, snapshots, relationships, and constraints. |

## 3. Common Transaction Processing Lifecycle

MTA, cancellation, reinstatement, and OOS follow a common processing pattern.

```text
Receive Request
      |
      v
Validate Policy Exists
      |
      v
Lock Relevant Policy Period
      |
      v
Validate Business Conditions
      |
      v
Create PENDING Transaction
      |
      v
Capture BEFORE Snapshot
      |
      v
Apply Policy Period Change
      |
      v
Capture AFTER Snapshot
      |
      v
Mark Transaction COMPLETED
      |
      v
Return Transaction Response
```

Renewal follows the same overall principles but has additional steps because it expires the existing period and creates a new one.

### Processing sequence

1. The controller receives the request.
2. Bean Validation validates the request DTO.
3. The service verifies that the policy exists.
4. The service retrieves the relevant policy period using a locking repository method.
5. Business validations are performed.
6. A transaction record is created with status `PENDING`.
7. A BEFORE snapshot is persisted.
8. The policy-period state is updated.
9. An AFTER snapshot is persisted.
10. The transaction is marked `COMPLETED`.
11. A `PolicyTransactionResponse` is returned.

The transaction record, period update, and snapshots participate in the same database transaction.

## 4. Transaction Management

Each public transaction-processing method in `PolicyTransactionService` is annotated with Spring's `@Transactional`:

- `processMta`
- `processRenewal`
- `processCancellation`
- `processReinstatement`
- `processOos`

This establishes a database transaction boundary around the complete operation.

### Atomicity

The following operations are expected to succeed or fail together:

- Transaction record creation
- BEFORE snapshot creation
- Policy-period modification
- AFTER snapshot creation
- Transaction completion

If an unchecked exception occurs during processing, Spring's default transaction rollback behaviour applies.

For example, if the policy-period update succeeds but snapshot persistence subsequently fails, the surrounding transaction is rolled back rather than leaving a partially completed transaction.

### Flush versus commit

The service uses `saveAndFlush()` in selected operations, including snapshot creation.

A flush synchronizes pending persistence changes with the database inside the current transaction.

A flush is not an independent commit. The surrounding transaction remains responsible for final commit or rollback.

## 5. Concurrency Protection

### 5.1 Problem

Two requests may attempt to modify the same policy period concurrently.

Without appropriate locking, both requests could read the same state and attempt to apply conflicting changes.

### 5.2 Implementation

`PolicyPeriodRepository` defines the following locking method:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
    SELECT pp
    FROM PolicyPeriod pp
    WHERE pp.policy.id = :policyId
    AND pp.status = :status
    """)
Optional<PolicyPeriod> findByPolicyIdAndStatusForUpdate(
        @Param("policyId") UUID policyId,
        @Param("status") String status
);
```

The service uses this method to retrieve the relevant ACTIVE or CANCELLED period.

The pessimistic write lock protects the selected row while the transaction is being processed.

### 5.3 Operations using the lock

| Operation | Period status selected |
|---|---|
| MTA | ACTIVE |
| Renewal | ACTIVE |
| Cancellation | ACTIVE |
| Reinstatement | CANCELLED |
| OOS | ACTIVE |

The lock is held within the service transaction and released when that transaction completes.

The database also enforces a unique partial index to prevent more than one ACTIVE period for a policy.

These mechanisms provide complementary protection:

- Pessimistic locking protects transaction processing against concurrent updates to the selected period.
- The unique partial index protects the one-ACTIVE-period invariant at the database level.

## 6. Snapshot and Version Processing

### 6.1 Snapshot types

The implementation supports three snapshot types:

| Snapshot type | Purpose |
|---|---|
| INITIAL | Records the initial state of a policy period. |
| BEFORE | Records the period state before a transaction changes it. |
| AFTER | Records the period state after the transaction change. |

### 6.2 Snapshot attributes

The current snapshot contains:

- Policy ID
- Policy number
- Term number
- Start date
- End date
- Premium
- Coverage amount
- Status
- Issue timestamp

Snapshots are stored in the `policy_versions` table using PostgreSQL JSONB.

### 6.3 Version numbering

Version numbering is maintained independently for each policy period.

The service retrieves the latest version number using:

`findTopByPolicyPeriodIdOrderByVersionNumberDesc`

The next version number is calculated by adding one to the latest version.

If no initial version exists, processing fails with an exception rather than silently creating an incomplete version sequence.

### 6.4 Example: MTA

Assume an existing period has an INITIAL snapshot at version 1.

An MTA transaction creates:

| Version | Snapshot type | Meaning |
|---|---|---|
| 1 | INITIAL | Original period state |
| 2 | BEFORE | State immediately before MTA |
| 3 | AFTER | State after MTA |

A subsequent successful transaction continues from the latest version.

### 6.5 Snapshot persistence

The service builds a `LinkedHashMap` containing the snapshot attributes and persists it through `PolicyVersionRepository`.

The JSONB representation allows the system to preserve the relevant state without introducing a separate database column for every historical snapshot.

## 7. Renewal Processing Architecture

Renewal differs from the other transactions because it creates a new policy period.

### Processing sequence

```text
Receive Renewal Request
        |
        v
Find Policy
        |
        v
Lock ACTIVE Period
        |
        v
Verify Latest Term
        |
        v
Validate Renewal Effective Date
        |
        v
Create PENDING Renewal Transaction
        |
        v
Capture Old Period BEFORE Snapshot
        |
        v
Mark Old Period EXPIRED
        |
        v
Capture Old Period AFTER Snapshot
        |
        v
Create Next Policy Period
        |
        v
Create New Period INITIAL Snapshot
        |
        v
Link Resulting Period to Transaction
        |
        v
Mark Transaction COMPLETED
```

### Renewal validations

The service verifies that:

- The policy exists.
- An ACTIVE policy period exists.
- The ACTIVE period is the latest term.
- The renewal effective date is exactly one day after the existing period's end date.
- The new end date is after the renewal effective date.

### Period relationships

The old and new periods remain under the same policy identity.

For example:

| Attribute | Existing period | Renewed period |
|---|---|---|
| Policy number | Same policy number | Same policy number |
| Term number | 1 | 2 |
| Status after renewal | EXPIRED | ACTIVE |
| Start date | Original start date | Renewal effective date |
| End date | Original end date | New end date |

The renewal transaction references the existing period as its source and the new period as its resulting period.

The new period begins with version 1 and an INITIAL snapshot.

## 8. Operation-Specific Processing

### 8.1 MTA

MTA retains the existing period.

The service:

1. Locks the ACTIVE period.
2. Validates that the effective date is within the period.
3. Creates an MTA transaction.
4. Captures BEFORE.
5. Applies the optional revised premium and/or coverage amount.
6. Captures AFTER.
7. Completes the transaction.

### 8.2 Cancellation

Cancellation changes the period status from `ACTIVE` to `CANCELLED`.

The effective date must be within the active period.

The service captures BEFORE and AFTER snapshots and completes the cancellation transaction.

### 8.3 Reinstatement

Reinstatement changes the period status from `CANCELLED` to `ACTIVE`.

Before processing, the service checks that no other ACTIVE period exists.

The effective date must fall within the original period.

The original dates, premium, and coverage amount are retained.

### 8.4 OOS

OOS processing includes an additional conflict check.

The repository method is:

`existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan`

The service checks for a completed transaction on the same source period with an effective date later than the requested OOS effective date.

If such a transaction exists, the service throws an exception before creating the OOS transaction.

If no conflict exists, the service processes the requested changes using BEFORE and AFTER snapshots.

The current implementation does not replay or reconstruct historical transactions.

## 9. Transaction Number Generation

The service generates transaction numbers using a transaction-type prefix followed by a UUID.

| Transaction | Prefix |
|---|---|
| MTA | MTA- |
| Renewal | REN- |
| Cancellation | CAN- |
| Reinstatement | REI- |
| OOS | OOS- |

The database enforces uniqueness on `transaction_number`.

This is the current technical identifier strategy. A configurable business transaction-number sequence is not part of Day 15.

## 10. Transaction Date and Effective Date

The service maintains separate fields for:

- `effectiveDate`: The date on which the policy change applies.
- `transactionDate`: The date on which the operation is processed.

The current implementation assigns the transaction date using `LocalDate.now()`.

A configurable business date or business-calendar service is not implemented in this assignment.

## 11. Error and Rollback Behaviour

The service performs business validation before applying policy-period changes.

Examples of conditions that stop processing include:

- Policy does not exist.
- No relevant ACTIVE or CANCELLED period exists.
- Effective date is outside the permitted period.
- Renewal period is not the latest term.
- Renewal effective date is incorrect.
- Another ACTIVE period exists during reinstatement.
- A later-dated completed transaction conflicts with OOS processing.

The service throws exceptions for these conditions.

The exact HTTP error response is governed by the application's exception-handling configuration, not by this service architecture document.

Because transaction processing is transactional, failures during persistence also roll back the participating database changes.

## 12. Current Architecture Boundaries

The following capabilities are intentionally outside the Day 15 implementation:

| Capability | Current status |
|---|---|
| Idempotency keys | Not implemented; planned for Day 16. |
| Reversal and compensating transactions | Not implemented; planned for Day 16. |
| Persisted asynchronous workflow | Not implemented. |
| Configurable workflow engine | Not implemented; planned for Day 17. |
| Rule engine | Not implemented; planned for Day 18. |
| Transactional outbox | Not implemented; planned for Day 20. |
| Kafka event publishing | Not implemented; planned for Day 21. |
| Comprehensive audit-event management | Not implemented; planned for Day 22. |
| Historical OOS replay | Not implemented. |
| Configurable business date | Not implemented. |

The current service assigns `SYSTEM` as the transaction creator. It does not yet implement authenticated user attribution or permission-based transaction authorization.

These boundaries preserve the existing roadmap and avoid introducing future-day infrastructure prematurely.

## 13. Summary

Day 15 establishes a transactional policy-processing architecture based on:

- A dedicated policy transaction service.
- Separate policy and policy-period entities.
- Transactional database boundaries.
- Pessimistic write locking.
- BEFORE, AFTER, and INITIAL snapshots.
- Sequential period-level versioning.
- Database constraints for important domain invariants.
- Operation-specific business validation.

This foundation supports the current policy transaction operations while leaving idempotency, reversals, workflow orchestration, asynchronous processing, and advanced audit capabilities for their planned roadmap assignments.