# Day 16 – Payment Lifecycle, Premium Obligations and Idempotency

## 1. Introduction
Day 16 adds payment collection and premium-obligation capabilities to the Insurance Policy Management System (IPMS). It separates payment collection from premium allocation and introduces payment status history, allocation ledgers, premium-credit allocation and idempotent payment creation.

## 2. Objectives
- Represent premium charges and credits as obligations linked to policy periods and source policy transactions.
- Record manual payments and process collection outcomes.
- Allocate successful payments against outstanding obligations.
- Apply premium credits against outstanding charges using FIFO allocation.
- Preserve allocation history through append-only reversal entries.
- Support idempotent manual payment creation.
- Maintain payment status history and protect balances during concurrent reversals.

## 3. Scope
Included: premium obligations, manual payment recording, collection-result processing, payment allocation, premium-credit allocation, both allocation reversal workflows, idempotency, database constraints and automated tests.

The `GATEWAY` collection-source enum does not by itself indicate that a live payment-gateway integration has been implemented.

## 4. Domain Model
### 4.1 Premium Obligation
A premium obligation represents a charge or credit associated with a policy period and source policy transaction. It contains an obligation number, source type, obligation type, amount, currency, effective date, due date and status.

Source types: `NEW_BUSINESS`, `RENEWAL`, `MTA`, `REINSTATEMENT`, `CANCELLATION`, `OOS`.

Obligation types: `CHARGE`, `CREDIT`.

Statuses: `OPEN`, `PARTIALLY_SETTLED`, `SETTLED`, `CANCELLED`.

### 4.2 Payment
A payment is recorded against a policy period and contains a payment number, collection source, payment method, amount, currency, status, external reference and timestamps.

Collection sources: `MANUAL`, `GATEWAY`.

Payment methods: `UPI`, `CARD`, `BANK_TRANSFER`, `CASH`, `CHEQUE`, `OTHER`.

Statuses: `INITIATED`, `PENDING`, `SUCCEEDED`, `FAILED`, `CANCELLED`.

### 4.3 Allocations and Reversals
Payment allocations apply payment amounts to premium obligations. Premium-credit allocations apply credit obligations to charge obligations. Both use separate reversal entries linked to original allocation entries. The original entries are retained rather than overwritten.

### 4.4 Idempotency
An idempotency record is scoped by operation type and client key. A request hash detects payload mismatch. Completed requests can replay their stored response.

## 5. High-Level Lifecycle
1. A policy transaction produces a premium obligation.
2. A payment is recorded against the policy period.
3. The collection result is processed.
4. A successful payment is allocated against outstanding obligations.
5. Available premium credit is allocated against outstanding charges.
6. Corrections are represented by separate reversal entries.

Payment recording and allocation are separate operations; recording a payment does not automatically allocate it.

## 6. Financial Integrity Principles
- **Separate collection and allocation:** collection status and application of funds are different business concerns.
- **Append-only reversals:** retain original allocation rows and create linked compensating entries.
- **Balance protection:** validate available and outstanding balances before writing allocations or reversals.
- **Idempotent commands:** prevent duplicate manual payment creation on matching retries.

## 7. Main Components
| Component | Responsibility |
|---|---|
| `PaymentController` | Payment creation, collection result, allocation and reversal APIs |
| `PremiumCreditController` | Premium-credit allocation and reversal APIs |
| `PaymentService` | Manual payment and collection-result processing |
| `IdempotentPaymentService` | Idempotent manual payment entry point |
| `IdempotencyService` | Key validation, request hashing and response replay |
| `ObligationBalanceService` | Obligation balance support |
| `PaymentAllocationService` | Payment-to-obligation allocation |
| `PaymentAllocationReversalService` | Payment allocation reversal |
| `PremiumCreditAllocationService` | FIFO credit-to-charge allocation |
| `PremiumCreditAllocationReversalService` | Premium-credit allocation reversal |

## 8. Database Objects
Six tables were introduced: `premium_obligations`, `payments`, `payment_allocations`, `premium_credit_allocations`, `payment_status_history` and `idempotency_records`.

## 9. API Surface
| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/payments` | Record manual payment |
| POST | `/api/v1/payments/{paymentId}/collection-result` | Process collection result |
| POST | `/api/v1/payments/{paymentId}/allocate` | Allocate successful payment |
| POST | `/api/v1/payments/allocations/{allocationId}/reversal` | Reverse payment allocation |
| POST | `/api/v1/premium-credits/{creditObligationId}/allocate` | Allocate premium credit |
| POST | `/api/v1/premium-credits/allocations/{allocationId}/reversal` | Reverse credit allocation |

See [API Documentation](day-16-payment-api-documentation.md), [Processing Architecture](day-16-payment-processing-architecture.md), [Database Design](day-16-payment-database-design.md) and [Testing and Verification](day-16-testing-and-verification.md).
