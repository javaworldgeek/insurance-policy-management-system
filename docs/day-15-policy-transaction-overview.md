# Day 15 – Policy Transaction Overview

## 1. Introduction

Day 15 introduces the policy transaction foundation for the Insurance Policy Management System (IPMS).

The objective is to support changes to an issued policy throughout its lifecycle while preserving the policy's history and maintaining a clear distinction between the policy itself, its coverage periods, and the transactions that modify those periods.

The implementation covers five policy transactions:

1. Mid-Term Adjustment (MTA)
2. Renewal
3. Cancellation
4. Reinstatement
5. Out of Sequence (OOS) transaction

These operations are implemented synchronously using Spring Boot, Spring Data JPA, and PostgreSQL.

## 2. Objectives

The Day 15 implementation aims to:

- Support common post-issuance policy transactions.
- Separate policy identity from individual coverage periods.
- Maintain a permanent transaction record for each successfully processed operation.
- Capture policy state before and after a transaction.
- Maintain sequential policy-period versions.
- Protect concurrent policy updates through database locking.
- Enforce transaction-specific business validations.
- Preserve transaction and effective dates separately.

## 3. Domain Model Overview

The implementation introduces three supporting domain entities alongside the existing Policy entity.

### 3.1 Policy

The `Policy` entity represents the long-lived identity of an insurance contract.

It maintains references to the customer, insurance product, and originating policy application.

It also retains the existing policy-level fields, including policy number, dates, premium, coverage amount, issue date, and status.

### 3.2 Policy Period

The `PolicyPeriod` entity represents an individual coverage term under a policy.

A policy can have multiple periods, identified by an incrementing term number.

Each period maintains its own:

- Term number
- Start date and end date
- Premium
- Coverage amount
- Status
- Issue timestamp

The database enforces uniqueness for the combination of policy ID and term number.

A partial unique index ensures that a policy can have only one ACTIVE period at a time.

### 3.3 Policy Transaction

The `PolicyTransaction` entity records a business operation performed against a policy.

It captures:

- Transaction number
- Policy reference
- Source policy period
- Resulting policy period, when applicable
- Transaction type and status
- Effective date
- Transaction date
- Reason
- Creation details
- Optional reference to an original transaction

The source and resulting period references make it possible to identify which period was affected and whether the operation created a new period.

### 3.4 Policy Version

The `PolicyVersion` entity stores snapshots of policy-period state.

Each snapshot contains a JSONB representation of relevant policy attributes.

Supported snapshot types are:

- `INITIAL`
- `BEFORE`
- `AFTER`

Version numbers are sequential within each policy period.

## 4. Supported Policy Transactions

### 4.1 Mid-Term Adjustment (MTA)

MTA allows selected policy attributes to be revised during an active coverage period.

The current implementation supports changes to:

- Premium
- Coverage amount

Business validations include:

- The policy must exist.
- An ACTIVE policy period must exist.
- The effective date must fall within the active period.
- At least one revised attribute must be provided.
- Revised monetary values must satisfy request validation.

The service captures a BEFORE snapshot, applies the changes, captures an AFTER snapshot, and completes the transaction.

The existing policy period is retained.

### 4.2 Renewal

Renewal creates a new coverage period under the same policy identity.

The implementation:

1. Retrieves and locks the current ACTIVE period.
2. Confirms that it is the latest term.
3. Validates that the renewal effective date is the day after the existing period's end date.
4. Captures the existing period's BEFORE snapshot.
5. Marks the existing period as EXPIRED.
6. Captures its AFTER snapshot.
7. Creates the next policy period with an incremented term number.
8. Creates an INITIAL snapshot for the new period.
9. Completes the renewal transaction.

The policy number remains associated with the same policy identity.

### 4.3 Cancellation

Cancellation changes the status of an ACTIVE policy period to `CANCELLED`.

The effective date must fall within the period.

The implementation captures BEFORE and AFTER snapshots and records the cancellation transaction.

The period is retained rather than deleted.

### 4.4 Reinstatement

Reinstatement restores a previously cancelled policy period to `ACTIVE`.

The implementation validates that:

- The policy exists.
- A CANCELLED period is available.
- Another ACTIVE period does not already exist.
- The effective date falls within the original policy period.

The original period is restored without changing its dates, premium, or coverage amount.

BEFORE and AFTER snapshots are recorded.

### 4.5 Out of Sequence (OOS)

An OOS transaction represents a request whose effective date precedes a later-dated completed transaction on the same policy period.

The current implementation performs controlled conflict detection.

It:

1. Retrieves and locks the ACTIVE period.
2. Validates the effective date.
3. Checks whether a later-dated completed transaction exists on the same source period.
4. Rejects the request if such a transaction exists.
5. Otherwise captures BEFORE and AFTER snapshots and applies the requested premium or coverage change.

**Current limitation:** OOS processing does not replay historical transactions, reconstruct past policy states, or rewrite existing transaction history. It only detects the defined conflict and processes requests that pass the check.

## 5. Policy Period Statuses

The policy-period status values supported by the database are:

| Status | Meaning |
|---|---|
| ACTIVE | Coverage period is active. |
| EXPIRED | Coverage period has ended or has been superseded by renewal. |
| CANCELLED | Coverage period has been cancelled. |
| LAPSED | Coverage period is marked as lapsed. |

The current transaction implementation explicitly processes ACTIVE, EXPIRED, and CANCELLED states. LAPSED is included in the domain schema but does not have a dedicated Day 15 transaction operation.

## 6. Transaction Statuses

The database supports the following transaction statuses:

| Status | Meaning |
|---|---|
| PENDING | Transaction has been created but is not yet completed. |
| COMPLETED | Transaction processing has completed successfully. |
| REJECTED | Transaction has been rejected. |

For the five implemented operations, the service creates the transaction as PENDING and marks it COMPLETED within the same database transaction.

This is synchronous processing. A PENDING transaction is not maintained as a separate long-running workflow state.

An OOS conflict is rejected before a transaction record is created by the current service implementation.

## 7. Transaction and Effective Dates

The implementation maintains two distinct dates:

**Effective date**

The business date from which the policy change applies.

**Transaction date**

The date on which the transaction is processed.

Keeping these dates separate is important for policy administration, particularly for backdated changes and OOS scenarios.

The current implementation uses `LocalDate.now()` for the transaction date. A configurable business-date mechanism is not part of Day 15.

## 8. Transaction Processing Principles

The five transaction operations follow a common processing pattern:

1. Validate the request and policy state.
2. Retrieve and lock the relevant policy period.
3. Create a transaction record.
4. Capture the BEFORE snapshot.
5. Apply the business change.
6. Capture the AFTER snapshot.
7. Mark the transaction COMPLETED.

The operations use Spring's `@Transactional` boundary so that the transaction record, policy-period changes, and snapshots are committed together or rolled back on failure.

The policy-period repository uses a pessimistic write lock when retrieving a period for transaction processing.

## 9. Database Design

Day 15 introduces the following database tables:

| Table | Responsibility |
|---|---|
| `policies` | Stores policy identity and existing policy-level information. |
| `policy_periods` | Stores individual policy coverage terms. |
| `policy_transactions` | Stores policy business transactions. |
| `policy_versions` | Stores versioned policy-period snapshots. |

Important database constraints include:

- Unique policy number.
- Unique policy ID and term number combination.
- At most one ACTIVE period per policy.
- Unique policy-period version number.
- Foreign keys between policies, periods, transactions, and versions.
- Check constraints for supported transaction types and statuses.
- Check constraints for period dates, term numbers, premium, and coverage values.

The Day 15 schema also migrates existing policies into term 1 and creates an INITIAL snapshot where one does not already exist.

## 10. API Scope

The following transaction endpoints are implemented:

| Operation | HTTP method | Endpoint |
|---|---|---|
| MTA | POST | `/api/v1/policies/{policyId}/transactions` |
| Renewal | POST | `/api/v1/policies/{policyId}/transactions/renewal` |
| Cancellation | POST | `/api/v1/policies/{policyId}/transactions/cancellation` |
| Reinstatement | POST | `/api/v1/policies/{policyId}/transactions/reinstatement` |
| OOS | POST | `/api/v1/policies/{policyId}/transactions/oos` |

All five endpoints accept validated request DTOs and return a `PolicyTransactionResponse` with HTTP 201 for successful processing.

Detailed request and response contracts are documented separately in `day-15-policy-transaction-api-documentation.md`.

## 11. Architectural Decisions

| Decision | Rationale |
|---|---|
| Separate policy identity and policy periods | A policy can have multiple renewal terms without creating a new policy identity. |
| Persist policy transactions | Business changes must have an identifiable transaction record. |
| Store JSONB snapshots | Preserve the relevant policy-period state before and after changes. |
| Maintain period-level version numbers | Track changes independently for each coverage term. |
| Use pessimistic write locking | Prevent concurrent transaction processing from updating the same period simultaneously. |
| Use database constraints | Protect important domain invariants at the persistence layer. |
| Process transactions synchronously | Keep the Day 15 implementation within the current architecture and roadmap scope. |
| Keep OOS conflict detection limited | Avoid introducing historical replay and complex reconstruction before a dedicated design is agreed. |

## 12. Explicit Scope Boundaries

The following capabilities are not implemented as part of Day 15:

- Idempotency-key handling.
- Transaction reversal and compensating transaction processing.
- Persisted asynchronous transaction workflows.
- Maker-checker approval.
- Configurable business dates.
- Full historical OOS replay and reconstruction.
- Transactional outbox and event publishing.
- Kafka-based event processing.
- Dedicated permission-based transaction authorization.
- Comprehensive audit-event management.

These capabilities remain candidates for their appropriate assignments in the existing 30-day roadmap. Day 15 does not change or replace those assignments.

## 13. Summary

Day 15 establishes the foundation for post-issuance policy administration.

The system now supports MTA, renewal, cancellation, reinstatement, and controlled OOS processing.

By separating policy identity, coverage periods, transactions, and policy versions, the implementation establishes a structure for maintaining policy history and extending the lifecycle capabilities in subsequent roadmap assignments.
