# Day 16 – Payment and Premium Obligation Database Design

## 1. Overview
The Day 16 PostgreSQL schema introduces six tables for premium obligations, payments, payment allocations, premium-credit allocations, payment status history and idempotency.

Schema file: `src/main/resources/db/day16-payment-schema.sql`.

## 2. Table Inventory
| Table | Purpose |
|---|---|
| `premium_obligations` | Charge and credit obligations linked to policy periods and source transactions |
| `payments` | Payments recorded against policy periods |
| `payment_allocations` | Payment-to-obligation allocations and reversal entries |
| `premium_credit_allocations` | Credit-to-charge allocations and reversal entries |
| `payment_status_history` | Payment status transition history |
| `idempotency_records` | Idempotency key, request hash, status and response data |

## 3. Logical Relationships
```text
Policy Period
  +----< Premium Obligations >---- Source Policy Transaction
  |             |
  |             +----< Payment Allocations >---- Payments
  |             |
  |             +----< Premium Credit Allocations
  |
  +----< Payments
                  +----< Payment Status History

Idempotency Records
  unique scope: (operation_type, idempotency_key)
```
Payment allocations link payments to premium obligations. Premium-credit allocations link credit obligations to charge obligations. Both allocation tables support self-referencing reversal entries.

## 4. Table Details

### 4.1 `premium_obligations`
Represents a charge or credit generated from a policy transaction.

Key attributes:
- UUID identifier and unique `obligation_number`.
- `policy_period_id` foreign key.
- `source_transaction_id` foreign key to `policy_transactions`.
- `source_type`, `obligation_type`.
- `amount NUMERIC(12,2)`, `currency CHAR(3)` defaulting to INR.
- `effective_date`, `due_date`, `status`.

Source types: `NEW_BUSINESS`, `RENEWAL`, `MTA`, `REINSTATEMENT`, `CANCELLATION`, `OOS`.

Obligation types: `CHARGE`, `CREDIT`.

Statuses: `OPEN`, `PARTIALLY_SETTLED`, `SETTLED`, `CANCELLED`.

Indexes support policy-period, status and due-date queries.

### 4.2 `payments`
Records a payment against a policy period.

Key attributes:
- UUID identifier and unique `payment_number`.
- Policy-period foreign key.
- `collection_source`: `MANUAL` or `GATEWAY`.
- `payment_method`: `UPI`, `CARD`, `BANK_TRANSFER`, `CASH`, `CHEQUE`, `OTHER`.
- Amount and INR currency.
- `status`: `INITIATED`, `PENDING`, `SUCCEEDED`, `FAILED`, `CANCELLED`.
- External reference, received timestamp and created timestamp.

Indexes support policy-period, status and external-reference queries. The `GATEWAY` enum value does not prove a live gateway integration exists.

### 4.3 `payment_allocations`
Stores payment-to-obligation allocation and reversal entries.

Key attributes: `payment_id`, `premium_obligation_id`, `allocated_amount`, `allocated_at`, `allocation_type`, `reversal_of_allocation_id`.

`allocation_type` is `ALLOCATION` or `REVERSAL`. Check constraints enforce that normal allocations have no reversal reference and reversal entries have a reference. Indexes support payment and obligation lookups.

The original allocation remains unchanged; a reversal is stored as a separate linked row.

### 4.4 `premium_credit_allocations`
Stores credit-obligation-to-charge-obligation allocation and reversal entries.

Key attributes: `credit_obligation_id`, `charge_obligation_id`, amount, allocation timestamp, `allocation_type` and `reversal_of_allocation_id`.

Constraints ensure credit and charge obligations are distinct and enforce allocation/reversal reference consistency. Indexes support lookups by credit and charge obligation. FIFO allocation ordering is implemented by the application service.

### 4.5 `payment_status_history`
Stores payment status transitions with `payment_id`, `previous_status`, `new_status`, `changed_by` (default `SYSTEM`), remarks and `changed_at`.

Indexes support lookup by payment and timestamp.

### 4.6 `idempotency_records`
Stores UUID identifier, `idempotency_key`, `operation_type`, SHA-256 `request_hash CHAR(64)`, status, resource identifier, response status, response body as `JSONB`, and timestamps.

Statuses: `PROCESSING`, `COMPLETED`, `FAILED`.

Unique constraint: `uk_idempotency_operation_key` on `(operation_type, idempotency_key)`. An index supports `created_at` queries.

## 5. Integrity Strategy
The schema uses primary keys, foreign keys, unique constraints, check constraints, monetary precision and indexes. Database constraints complement service validation; they do not replace business eligibility or balance calculations.

## 6. Append-Only Allocation Ledger
Example:
```text
Original: allocation_id=A1, type=ALLOCATION, amount=600.00, reversal_of=NULL
Reversal: allocation_id=A2, type=REVERSAL, amount=200.00, reversal_of=A1
```
The original is retained. Net allocation is derived by considering the original and linked reversal entries. The service must prevent total reversals from exceeding the original amount.

## 7. Idempotency Persistence
The uniqueness boundary is the combination of operation type and key. For manual payment creation, the operation type is `MANUAL_PAYMENT`. The service hashes the request, inserts using PostgreSQL conflict handling, locks the record and either executes, replays or rejects the request.

Idempotency and payment creation share a transaction. If the transaction rolls back, a newly inserted idempotency record also rolls back; the current workflow does not persist a durable failed row for that rolled-back attempt.

## 8. Transactional Consistency
Services coordinate balance checks and allocation writes within transaction boundaries. Reversal operations use locking and validation to prevent concurrent over-reversal. PostgreSQL constraints provide referential and structural integrity while services enforce business rules.

## 9. Schema Initialization
The Day 16 schema is `src/main/resources/db/day16-payment-schema.sql`. The test application configuration includes this schema in its initialization locations. The schema was executed against the PostgreSQL 16 Docker environment during implementation.
