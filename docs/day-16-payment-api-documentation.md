# Day 16 – Payment and Premium Credit API Documentation

## 1. Overview
Day 16 exposes APIs for manual payment recording, collection-result processing, payment allocation and reversal, and premium-credit allocation and reversal.

Controllers: `PaymentController`, `PremiumCreditController`.

## 2. API Summary
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/payments` | Record a manual payment |
| POST | `/api/v1/payments/{paymentId}/collection-result` | Process collection result |
| POST | `/api/v1/payments/{paymentId}/allocate` | Allocate successful payment |
| POST | `/api/v1/payments/allocations/{allocationId}/reversal` | Reverse payment allocation |
| POST | `/api/v1/premium-credits/{creditObligationId}/allocate` | Allocate premium credit |
| POST | `/api/v1/premium-credits/allocations/{allocationId}/reversal` | Reverse premium-credit allocation |

## 3. Payment APIs

### 3.1 Record Manual Payment
**POST** `/api/v1/payments`

Headers: `Content-Type: application/json`; optional `Idempotency-Key`.

Request:
```json
{
  "policyPeriodId": "550e8400-e29b-41d4-a716-446655440000",
  "paymentMethod": "UPI",
  "amount": 15000.00,
  "externalReference": "UPI-TXN-20270101001",
  "remarks": "Initial premium payment"
}
```

| Field | Type | Required | Validation |
|---|---|---|---|
| `policyPeriodId` | UUID | Yes | Not null |
| `paymentMethod` | String | Yes | Not null |
| `amount` | Decimal | Yes | Minimum 0.01; 10 integer digits and 2 fractional digits maximum |
| `externalReference` | String | No | Maximum 100 characters |
| `remarks` | String | No | Maximum 500 characters |

Payment methods: `UPI`, `CARD`, `BANK_TRANSFER`, `CASH`, `CHEQUE`, `OTHER`.

**Success:** `201 Created`, response type `PaymentResponse`; `Location` header points to `/api/v1/payments/{paymentId}`.

Response fields: `id`, `paymentNumber`, `policyPeriodId`, `collectionSource`, `paymentMethod`, `amount`, `currency`, `status`, `externalReference`, `receivedAt`, `createdAt`.

Illustrative response:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "paymentNumber": "PAY-EXAMPLE",
  "policyPeriodId": "550e8400-e29b-41d4-a716-446655440000",
  "collectionSource": "MANUAL",
  "paymentMethod": "UPI",
  "amount": 15000.00,
  "currency": "INR",
  "status": "INITIATED",
  "externalReference": "UPI-TXN-20270101001",
  "receivedAt": null,
  "createdAt": "2027-01-01T10:00:00"
}
```
Generated identifiers, payment numbers and timestamps are examples, not fixed values.

#### Idempotency
If `Idempotency-Key` is omitted, `PaymentService` is invoked. If supplied, `IdempotentPaymentService` is invoked using operation type `MANUAL_PAYMENT`.

A completed request with the same operation/key and same payload can replay its stored response. Reuse with a different payload, or a record in processing/failed state, is rejected as a conflict. This header-based idempotency behaviour is documented for manual payment creation; do not assume it applies to other endpoints.

### 3.2 Process Collection Result
**POST** `/api/v1/payments/{paymentId}/collection-result`

Path parameter: `paymentId` (UUID).

Request:
```json
{
  "status": "SUCCEEDED",
  "remarks": "Payment confirmed"
}
```

`status` is mandatory. `remarks` is optional and limited to 500 characters.

Statuses: `INITIATED`, `PENDING`, `SUCCEEDED`, `FAILED`, `CANCELLED`.

**Success:** `200 OK`, response type `PaymentResponse` containing updated payment details.

### 3.3 Allocate Payment
**POST** `/api/v1/payments/{paymentId}/allocate`

Path parameter: `paymentId` (UUID). No request body.

**Success:** `200 OK`, response type `PaymentAllocationResponse`.

```json
{
  "paymentId": "550e8400-e29b-41d4-a716-446655440001",
  "paymentNumber": "PAY-EXAMPLE",
  "totalAllocatedAmount": 15000.00,
  "unallocatedAmount": 0.00,
  "allocations": [
    {
      "obligationId": "550e8400-e29b-41d4-a716-446655440002",
      "obligationNumber": "OBL-EXAMPLE",
      "allocatedAmount": 15000.00
    }
  ]
}
```

Top-level fields: `paymentId`, `paymentNumber`, `totalAllocatedAmount`, `unallocatedAmount`, `allocations`. Each detail contains `obligationId`, `obligationNumber`, `allocatedAmount`.

### 3.4 Reverse Payment Allocation
**POST** `/api/v1/payments/allocations/{allocationId}/reversal`

Path parameter: `allocationId` (UUID).

Request:
```json
{ "reversalAmount": 2000.00 }
```
`reversalAmount` is mandatory, at least 0.01, with at most 10 integer digits and 2 decimal places.

**Success:** `200 OK`, response type `PaymentAllocationReversalResponse`.

```json
{
  "originalAllocationId": "550e8400-e29b-41d4-a716-446655440010",
  "reversalAllocationId": "550e8400-e29b-41d4-a716-446655440011",
  "paymentId": "550e8400-e29b-41d4-a716-446655440001",
  "premiumObligationId": "550e8400-e29b-41d4-a716-446655440002",
  "originalAllocatedAmount": 15000.00,
  "reversedAmount": 2000.00,
  "remainingReversibleAmount": 13000.00,
  "updatedOutstandingAmount": 2000.00
}
```

The response identifies the original and reversal entries and reports the remaining reversible amount and updated outstanding amount.

## 4. Premium Credit APIs

### 4.1 Allocate Premium Credit
**POST** `/api/v1/premium-credits/{creditObligationId}/allocate`

Path parameter: `creditObligationId` (UUID). No request body. The service applies FIFO allocation against outstanding charge obligations.

**Success:** `200 OK`, response type `PremiumCreditAllocationResponse`.

```json
{
  "creditObligationId": "550e8400-e29b-41d4-a716-446655440020",
  "creditObligationNumber": "CREDIT-EXAMPLE",
  "totalAllocatedAmount": 5000.00,
  "remainingCreditAmount": 0.00,
  "allocations": [
    {
      "chargeObligationId": "550e8400-e29b-41d4-a716-446655440021",
      "chargeObligationNumber": "CHARGE-EXAMPLE",
      "allocatedAmount": 5000.00
    }
  ]
}
```

Top-level fields: `creditObligationId`, `creditObligationNumber`, `totalAllocatedAmount`, `remainingCreditAmount`, `allocations`. Each detail contains `chargeObligationId`, `chargeObligationNumber`, `allocatedAmount`.

### 4.2 Reverse Premium Credit Allocation
**POST** `/api/v1/premium-credits/allocations/{allocationId}/reversal`

Path parameter: `allocationId` (UUID).

Request:
```json
{ "reversalAmount": 1000.00 }
```
`reversalAmount` is mandatory, at least 0.01, with at most 10 integer digits and 2 decimal places.

**Success:** `200 OK`, response type `PremiumCreditAllocationReversalResponse`.

```json
{
  "originalAllocationId": "550e8400-e29b-41d4-a716-446655440030",
  "reversalAllocationId": "550e8400-e29b-41d4-a716-446655440031",
  "creditObligationId": "550e8400-e29b-41d4-a716-446655440020",
  "chargeObligationId": "550e8400-e29b-41d4-a716-446655440021",
  "originalAllocatedAmount": 5000.00,
  "reversedAmount": 1000.00,
  "remainingReversibleAmount": 4000.00,
  "updatedAvailableCreditAmount": 1000.00,
  "updatedOutstandingChargeAmount": 1000.00
}
```

## 5. Validation and Error Handling
Request DTO validation includes required identifiers, payment method, amount, collection status and reversal amount; positive monetary values; maximum two decimal places; external-reference length of 100; and remarks length of 500.

Controllers use `@Valid`. Business conflicts can result from idempotency-key reuse, balance checks or reversal limits. The exact error response body and complete exception-to-status mapping should be documented against the global exception handler; they are not asserted here.

## 6. Lifecycle Notes
Payment recording, collection-result processing and allocation are separate operations. Allocation reversal creates a new ledger entry and retains the original allocation. The JSON examples are illustrative.
