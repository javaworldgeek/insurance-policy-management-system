# Day 16 – Payment Processing Architecture

## 1. Introduction
Day 16 adds payment collection, obligation allocation, premium-credit allocation, reversals and idempotent payment creation within the existing Spring Boot application and modular package structure.

## 2. Logical Architecture
```text
                         REST Clients
                              |
             +----------------+----------------+
             |                                 |
     PaymentController                PremiumCreditController
             |                                 |
     +-------+---------+              +--------+----------------+
     |                 |              |                         |
 PaymentService  IdempotentPayment  PremiumCreditAllocation  PremiumCredit
                      Service          Service              AllocationReversal
                         |                                      Service
                  IdempotencyService
             |                 |
             +------ Repositories ------+
                            |
                        PostgreSQL
```
This is a logical responsibility diagram; services collaborate through Spring-managed dependencies and repositories.

## 3. Controller Layer
### 3.1 PaymentController
Base path: `/api/v1/payments`. It exposes manual payment creation, collection-result processing, payment allocation and payment allocation reversal. If `Idempotency-Key` is absent, payment creation delegates to `PaymentService`; if supplied, it delegates to `IdempotentPaymentService`.

### 3.2 PremiumCreditController
Base path: `/api/v1/premium-credits`. It exposes premium-credit allocation and premium-credit allocation reversal.

## 4. Service Layer
### 4.1 PaymentService
Records manual payments against policy periods and processes payment collection results.

### 4.2 IdempotentPaymentService
Provides the idempotent manual-payment workflow using operation type `MANUAL_PAYMENT`. It coordinates idempotency processing and payment creation in a transaction.

### 4.3 IdempotencyService
The service:
1. Validates operation type and key.
2. Serializes and hashes the request using SHA-256.
3. Attempts insertion using PostgreSQL `ON CONFLICT DO NOTHING`.
4. Locks and reads the idempotency row.
5. Compares the stored and incoming request hashes.
6. Replays a completed matching response.
7. Rejects payload mismatch or processing/failed records as conflicts.
8. Persists response details when the operation completes.

The service uses `Propagation.MANDATORY`, so it must execute within an existing transaction. Payment creation and idempotency handling share a transaction. If that transaction rolls back, its new idempotency row rolls back too; the current workflow does not retain a durable failed record for that rolled-back attempt.

### 4.4 ObligationBalanceService
Provides balance-related support for obligation and payment processing.

### 4.5 PaymentAllocationService
Allocates a successful payment against eligible outstanding premium obligations and returns allocated and unallocated amounts with allocation details.

### 4.6 PaymentAllocationReversalService
Checks the remaining reversible amount and creates a separate reversal entry linked to the original allocation. It does not overwrite the original allocation.

### 4.7 PremiumCreditAllocationService
Allocates available credit against outstanding charge obligations using FIFO ordering.

### 4.8 PremiumCreditAllocationReversalService
Creates a separate reversal entry and reports updated available-credit and outstanding-charge balances.

## 5. Transaction and Consistency Boundaries
Financial balance checks and writes must commit atomically. Allocation services validate eligible balances before creating ledger entries. Reversal services protect against reversing more than the remaining reversible amount.

The idempotency service requires a caller-managed transaction. The idempotent payment workflow coordinates the idempotency record and payment operation within that transaction.

## 6. Payment Creation Sequence
```text
Client -> PaymentController
  |
  +-- no Idempotency-Key --> PaymentService
  |
  +-- key supplied -------> IdempotentPaymentService
                                |
                          IdempotencyService
                                |
                      validate / hash / lock
                                |
                      execute or replay result
                                |
                            PostgreSQL
```

## 7. Payment Allocation Sequence
```text
Client
  -> PaymentController
  -> PaymentAllocationService
  -> Load payment and validate eligibility
  -> Find outstanding premium obligations
  -> Calculate allocatable balances
  -> Persist allocation entries
  -> Return PaymentAllocationResponse
```

## 8. Payment Reversal Sequence
```text
Client
  -> PaymentController
  -> PaymentAllocationReversalService
  -> Load original allocation
  -> Determine amount already reversed
  -> Validate requested reversal
  -> Insert separate reversal entry
  -> Return updated balance information
```

## 9. Premium Credit Allocation Sequence
```text
Client
  -> PremiumCreditController
  -> PremiumCreditAllocationService
  -> Load available credit
  -> Find eligible outstanding charges
  -> Apply FIFO allocation
  -> Persist allocation entries
  -> Return PremiumCreditAllocationResponse
```

## 10. Persistence and Audit
Repositories persist idempotency records, payments, payment allocations, payment status history, premium obligations and premium-credit allocations.

Audit/traceability is provided by payment status history, original and reversal allocation rows, and idempotency request/response information.

## 11. Design Considerations
- Keep collection and allocation as separate operations.
- Keep controllers thin and business rules in services.
- Use database constraints in addition to service validation.
- Preserve original financial allocation entries.
- Use locking and transactional balance checks for concurrent reversals.
- Scope idempotency by operation type and key.
- Do not infer a live gateway integration from the `GATEWAY` enum.
