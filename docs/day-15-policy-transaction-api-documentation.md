# **Day 15 – Policy Transaction API Documentation**

## **1. Overview**

Day 15 introduces REST APIs for processing five major policy transactions:

1. Mid-Term Adjustment (MTA)
2. Renewal
3. Cancellation
4. Reinstatement
5. Out of Sequence (OOS)

All transaction endpoints are exposed through `PolicyController` under:

`/api/v1/policies`

Successful transaction requests return HTTP **201 Created** with a `PolicyTransactionResponse`.

## **2. API Summary**

| Operation     | HTTP Method | Endpoint                                 | Success Status |
| ------------- | ----------- | ---------------------------------------- | -------------- |
| MTA           | POST        | `/{policyId}/transactions`               | 201 Created    |
| Renewal       | POST        | `/{policyId}/transactions/renewal`       | 201 Created    |
| Cancellation  | POST        | `/{policyId}/transactions/cancellation`  | 201 Created    |
| Reinstatement | POST        | `/{policyId}/transactions/reinstatement` | 201 Created    |
| OOS           | POST        | `/{policyId}/transactions/oos`           | 201 Created    |

Complete endpoint paths:

- `POST /api/v1/policies/{policyId}/transactions`
- `POST /api/v1/policies/{policyId}/transactions/renewal`
- `POST /api/v1/policies/{policyId}/transactions/cancellation`
- `POST /api/v1/policies/{policyId}/transactions/reinstatement`
- `POST /api/v1/policies/{policyId}/transactions/oos`

`policyId` is the UUID of the policy being transacted.

## **3. Mid-Term Adjustment (MTA)**

### **Endpoint**

`POST /api/v1/policies/{policyId}/transactions`

### **Purpose**

Updates selected policy attributes during an active policy period without creating a new policy period.

### **Request fields**

| Field                 | Type       | Mandatory   | Validation                                                   |
| --------------------- | ---------- | ----------- | ------------------------------------------------------------ |
| effectiveDate         | LocalDate  | Yes         | Must not be null                                             |
| revisedPremium        | BigDecimal | Conditional | Minimum 0.01; maximum 10 integer digits and 2 decimal places |
| revisedCoverageAmount | BigDecimal | Conditional | Minimum 0.01; maximum 12 integer digits and 2 decimal places |
| reason                | String     | Yes         | Must not be blank                                            |

At least one of `revisedPremium` or `revisedCoverageAmount` must be provided.

### **Sample request**

```
{
  "effectiveDate": "2027-04-01",
  "revisedPremium": 14500.00,
  "revisedCoverageAmount": 1200000.00,
  "reason": "Customer requested an increase in coverage"
}
```

### **Processing behaviour**

- The policy must exist.
- An active policy period must be available.
- The effective date must fall within the active period.
- A BEFORE snapshot is captured.
- The requested policy attributes are updated.
- An AFTER snapshot is captured.
- The transaction is marked COMPLETED.

The source and resulting policy period are the same.

## **4. Renewal**

### **Endpoint**

`POST /api/v1/policies/{policyId}/transactions/renewal`

### **Purpose**

Renews an existing policy by expiring its current period and creating the next policy period under the same policy identity.

### **Request fields**

| Field                 | Type       | Mandatory | Validation                                                   |
| --------------------- | ---------- | --------- | ------------------------------------------------------------ |
| effectiveDate         | LocalDate  | Yes       | Must not be null                                             |
| newEndDate            | LocalDate  | Yes       | Must be after effectiveDate                                  |
| revisedPremium        | BigDecimal | Yes       | Minimum 0.01; maximum 10 integer digits and 2 decimal places |
| revisedCoverageAmount | BigDecimal | Yes       | Minimum 0.01; maximum 12 integer digits and 2 decimal places |
| reason                | String     | Yes       | Must not be blank                                            |

### **Sample request**

```
{
  "effectiveDate": "2028-01-01",
  "newEndDate": "2028-12-31",
  "revisedPremium": 15000.00,
  "revisedCoverageAmount": 1500000.00,
  "reason": "Annual policy renewal"
}
```

### **Processing behaviour**

- The policy must exist.
- The current active period must be the latest policy term.
- The renewal effective date must be exactly one day after the current period's end date.
- The new end date must be after the renewal effective date.
- A BEFORE snapshot is captured for the existing period.
- The existing period is marked EXPIRED.
- An AFTER snapshot is captured for the expired period.
- A new policy period is created with the next term number.
- The new period receives an INITIAL snapshot.
- The renewal transaction is marked COMPLETED.

The policy number remains unchanged. The new policy period receives its own version sequence.

## **5. Cancellation**

### **Endpoint**

`POST /api/v1/policies/{policyId}/transactions/cancellation`

### **Purpose**

Cancels the active policy period while preserving the policy and transaction history.

### **Request fields**

| Field         | Type      | Mandatory | Validation        |
| ------------- | --------- | --------- | ----------------- |
| effectiveDate | LocalDate | Yes       | Must not be null  |
| reason        | String    | Yes       | Must not be blank |

### **Sample request**

```
{
  "effectiveDate": "2027-06-30",
  "reason": "Customer requested policy cancellation"
}
```

### **Processing behaviour**

- The policy must have an active period.
- The effective date must fall within the active period.
- A BEFORE snapshot is captured.
- The period status is changed to CANCELLED.
- An AFTER snapshot is captured.
- The transaction is marked COMPLETED.

The policy period is retained; it is not deleted.

## **6. Reinstatement**

### **Endpoint**

`POST /api/v1/policies/{policyId}/transactions/reinstatement`

### **Purpose**

Reinstates a previously cancelled policy period.

### **Request fields**

| Field         | Type      | Mandatory | Validation        |
| ------------- | --------- | --------- | ----------------- |
| effectiveDate | LocalDate | Yes       | Must not be null  |
| reason        | String    | Yes       | Must not be blank |

### **Sample request**

```
{
  "effectiveDate": "2027-07-15",
  "reason": "Customer fulfilled reinstatement requirements"
}
```

### **Processing behaviour**

- The policy must have a CANCELLED period.
- An active period must not already exist.
- The reinstatement effective date must fall within the original policy period.
- A BEFORE snapshot is captured.
- The period status is changed to ACTIVE.
- An AFTER snapshot is captured.
- The transaction is marked COMPLETED.

The existing period is reinstated. Its dates, premium and coverage amount remain unchanged by this implementation.

## **7. Out of Sequence (OOS)**

### **Endpoint**

`POST /api/v1/policies/{policyId}/transactions/oos`

### **Purpose**

Supports a policy adjustment with an effective date earlier than an existing transaction, subject to the implemented conflict checks.

### **Request fields**

| Field                 | Type       | Mandatory   | Validation                                                   |
| --------------------- | ---------- | ----------- | ------------------------------------------------------------ |
| effectiveDate         | LocalDate  | Yes         | Must not be null                                             |
| revisedPremium        | BigDecimal | Conditional | Minimum 0.01; maximum 10 integer digits and 2 decimal places |
| revisedCoverageAmount | BigDecimal | Conditional | Minimum 0.01; maximum 12 integer digits and 2 decimal places |
| reason                | String     | Yes         | Must not be blank                                            |

At least one of `revisedPremium` or `revisedCoverageAmount` must be provided.

### **Sample request**

```
{
  "effectiveDate": "2027-03-01",
  "revisedPremium": 13500.00,
  "reason": "Correction to an earlier policy adjustment"
}
```

### **Processing behaviour**

- The policy must exist and have an active period.
- The effective date must fall within that period.
- The service checks whether a later-dated COMPLETED transaction exists on the same source period.
- If such a transaction exists, the OOS request is rejected.
- Otherwise, BEFORE and AFTER snapshots are captured and the requested attributes are updated.
- The transaction is marked COMPLETED.

**Important limitation:** The current OOS implementation performs conflict detection only. It does not replay later transactions, reconstruct historical policy states, or rewrite existing transaction history.

## **8. Transaction Response**

All five transaction endpoints return `PolicyTransactionResponse`.

### **Response fields**

| Field             | Type          | Description                                      |
| ----------------- | ------------- | ------------------------------------------------ |
| id                | UUID          | Transaction record identifier                    |
| transactionNumber | String        | Generated transaction reference                  |
| policyId          | UUID          | Policy identifier                                |
| transactionType   | String        | MTA, RENEWAL, CANCELLATION, REINSTATEMENT or OOS |
| status            | String        | Transaction processing status                    |
| effectiveDate     | LocalDate     | Business-effective date of the transaction       |
| transactionDate   | LocalDate     | Date on which the transaction is processed       |
| reason            | String        | Transaction reason                               |
| sourcePeriodId    | UUID          | Source policy period                             |
| resultingPeriodId | UUID          | Resulting policy period                          |
| createdAt         | LocalDateTime | Transaction creation timestamp                   |

### **Illustrative response**

```
{
  "id": "11111111-1111-1111-1111-111111111111",
  "transactionNumber": "MTA-22222222-2222-2222-2222-222222222222",
  "policyId": "33333333-3333-3333-3333-333333333333",
  "transactionType": "MTA",
  "status": "COMPLETED",
  "effectiveDate": "2027-04-01",
  "transactionDate": "2027-04-01",
  "reason": "Customer requested an increase in coverage",
  "sourcePeriodId": "44444444-4444-4444-4444-444444444444",
  "resultingPeriodId": "44444444-4444-4444-4444-444444444444",
  "createdAt": "2027-04-01T10:30:00"
}
```

The values above are illustrative and do not represent an actual transaction response.

## **9. Transaction Number Convention**

The implementation generates transaction numbers using a transaction-type prefix followed by a UUID.

| Transaction   | Prefix |
| ------------- | ------ |
| MTA           | MTA-   |
| Renewal       | REN-   |
| Cancellation  | CAN-   |
| Reinstatement | REI-   |
| OOS           | OOS-   |

The transaction number is unique and is persisted with the transaction record.

## **10. Validation and Error Handling**

All transaction request bodies use `@Valid` in the controller.

Bean Validation checks the request DTO constraints before invoking the corresponding service method.

Business validations are performed inside `PolicyTransactionService`. Examples include:

- Policy existence.
- Availability of the required policy period.
- Effective-date eligibility.
- Renewal term sequencing.
- Reinstatement eligibility.
- OOS transaction conflict detection.

Database and business-operation failures are handled through the application's existing exception-handling mechanism.

The exact HTTP status and error response for each failure should be documented against the corresponding exception mappings in `GlobalExceptionHandler`; this document does not assume an unverified error contract.

## **11. Transaction Processing Guarantees**

Each transaction service operation is executed within a Spring `@Transactional` boundary.

The transaction record, policy period updates and policy snapshots participate in the same database transaction.

A successful operation commits its changes together. An exception during processing causes the database transaction to roll back.

The API does not expose a separate asynchronous approval or pending-processing workflow in this implementation.

## **12. Current API Scope and Limitations**

The following capabilities are intentionally outside the current Day 15 API implementation:

- Request idempotency and duplicate-request protection.
- Reversal and compensating transaction processing.
- Maker-checker approval workflow.
- Asynchronous transaction processing.
- Full OOS historical replay and reconstruction.
- Actor-based audit attribution and detailed audit event history.
- Permission-based authorization for individual transaction operations.

These capabilities remain subjects for their relevant assignments in the agreed project roadmap.

## **13. Summary**

Day 15 establishes the policy transaction API layer for MTA, Renewal, Cancellation, Reinstatement and OOS.

The implementation uses dedicated request DTOs, Bean Validation, a common transaction response, transactional service processing and policy-period snapshots.

The APIs provide the foundation for the next stages of policy lifecycle management and transaction reliability in the IPMS.