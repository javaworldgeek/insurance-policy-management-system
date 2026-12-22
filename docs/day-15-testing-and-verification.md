# **Day 15 – Testing and Verification**

**File:** `docs/day-15-testing-and-verification.md`

## **1. Overview**

Day 15 introduces policy transaction processing for five major insurance operations:

1. Mid-Term Adjustment (MTA)
2. Renewal
3. Cancellation
4. Reinstatement
5. Out of Sequence (OOS)

Testing focuses on validating transaction business rules, policy-period changes, snapshot creation, transaction history and database consistency.

The implementation uses:

- JUnit 6
- Mockito 5
- Spring Boot testing
- Testcontainers 2.0.5
- PostgreSQL 16
- JaCoCo 0.8.13

## **2. Testing Strategy**

The Day 15 testing strategy covers three levels.

| Testing level       | Objective                                              |
| ------------------- | ------------------------------------------------------ |
| Unit testing        | Validate transaction business logic independently      |
| Integration testing | Validate service, repository and database interactions |
| Controller testing  | Validate REST API behaviour and request validation     |

The tests collectively verify that policy transactions produce the expected business state and preserve transaction history.

## **3. Unit Testing – PolicyTransactionServiceTest**

**Test class:** `PolicyTransactionServiceTest`

The service unit tests validate the business rules implemented in `PolicyTransactionService`.

The verified test execution reported **32 passing tests**.

### **3.1 MTA scenarios**

- Successful MTA processing.
- Policy existence validation.
- Active policy-period validation.
- Effective-date validation.
- Premium modification.
- Coverage modification.
- BEFORE snapshot creation.
- AFTER snapshot creation.
- Transaction completion.

### **3.2 Renewal scenarios**

- Successful renewal.
- Policy existence validation.
- Active period validation.
- Latest-term validation.
- Renewal effective-date validation.
- New end-date validation.
- Existing period expiration.
- New policy-period creation.
- INITIAL snapshot creation.
- Transaction completion.

### **3.3 Cancellation scenarios**

- Successful cancellation.
- Active period validation.
- Effective-date validation.
- BEFORE and AFTER snapshot creation.
- Policy-period status update.

### **3.4 Reinstatement scenarios**

- Successful reinstatement.
- Cancelled-period validation.
- Existing active-period conflict validation.
- Effective-date validation.
- Preservation of original premium and coverage.
- BEFORE and AFTER snapshot creation.

### **3.5 OOS scenarios**

- Successful OOS processing.
- Effective-date validation.
- Revised premium processing.
- Revised coverage processing.
- Later completed transaction conflict detection.
- Transaction rejection when a conflict exists.
- BEFORE and AFTER snapshot creation.

## **4. Integration Testing – PolicyTransactionIntegrationTest**

**Test class:** `PolicyTransactionIntegrationTest`

The integration tests validate transaction processing against the database.

The verified test execution reported **11 passing tests**.

The integration testing focuses on:

- Persistence of policy transactions.
- Policy-period status changes.
- Creation of new policy periods during renewal.
- Policy-version persistence.
- JSONB snapshot storage.
- Source and resulting period relationships.
- Transaction status persistence.
- Database constraint enforcement.

Integration testing is particularly important because policy transaction processing involves multiple related database records.

A transaction must not leave the policy period updated while its transaction record or snapshots are missing.

## **5. Controller Testing – PolicyControllerTest**

**Test class:** `PolicyControllerTest`

The controller tests validate the REST API layer.

The verified test execution reported **10 passing tests**.

The controller testing covers:

- MTA endpoint.
- Renewal endpoint.
- Cancellation endpoint.
- Reinstatement endpoint.
- OOS endpoint.
- Request-to-service delegation.
- Response construction.
- HTTP 201 Created on successful transaction processing.
- Request validation through `@Valid`.

The controller tests ensure that the REST layer correctly delegates business operations to `PolicyTransactionService`.

## **6. Transaction Integrity Verification**

An important objective of Day 15 is ensuring that policy transaction processing is atomic.

Each transaction service operation uses Spring's `@Transactional` boundary.

The following operations must participate in the same database transaction:

1. Transaction record creation.
2. BEFORE snapshot creation.
3. Policy-period modification.
4. AFTER snapshot creation.
5. Transaction completion.

For renewal, the new policy period and its INITIAL snapshot must also be persisted within the same transaction.

If transaction processing fails and the exception causes rollback, the database must not retain a partially processed transaction.

## **7. Versioning Verification**

Policy-version testing validates the following rules:

| Scenario                  | Expected behaviour                 |
| ------------------------- | ---------------------------------- |
| Initial policy period     | Creates INITIAL version            |
| MTA                       | Creates BEFORE and AFTER snapshots |
| Cancellation              | Creates BEFORE and AFTER snapshots |
| Reinstatement             | Creates BEFORE and AFTER snapshots |
| OOS                       | Creates BEFORE and AFTER snapshots |
| Renewal – existing period | Creates BEFORE and AFTER snapshots |
| Renewal – new period      | Creates INITIAL version            |

Version numbers are sequential within each policy period.

A new renewal period starts its own version sequence from version 1.

## **8. Database Integrity Verification**

The Day 15 schema introduces database-level constraints to protect transaction consistency.

The testing strategy verifies:

- Unique policy term numbers within a policy.
- One ACTIVE policy period per policy.
- Unique transaction numbers.
- Valid transaction types and statuses.
- Unique version numbers within a policy period.
- Valid foreign-key relationships.
- Valid snapshot types.

These constraints provide an additional layer of protection beyond application-level validation.

## **9. Concurrency Verification**

The transaction service uses pessimistic locking when retrieving the active policy period for processing.

The repository method uses:

`@Lock(LockModeType.PESSIMISTIC_WRITE)`

This protects the selected policy-period row against competing updates while a transaction is executing.

The database also enforces the unique active-period constraint.

The presence of locking and database constraints should not be interpreted as proof that every concurrent transaction scenario has been stress-tested. Dedicated concurrent-load testing remains a separate consideration.

## **10. Build and Verification Commands**

Run the following command from the project root:

```
.\mvnw clean verify
```

This command performs:

1. Clean build.
2. Main-source compilation.
3. Test-source compilation.
4. Unit and integration test execution.
5. JaCoCo coverage collection.
6. Coverage quality-gate verification.
7. Maven verification lifecycle.

### **Expected result**

```
BUILD SUCCESS
```

The previously verified Day 15 build completed successfully, and JaCoCo reported:

```
All coverage checks have been met.
```

## **11. Verified Test Results**

The following results were recorded during Day 15 implementation verification.

| Test class                           | Tests passed |
| ------------------------------------ | ------------ |
| PolicyTransactionServiceTest         | 32           |
| PolicyTransactionIntegrationTest     | 11           |
| PolicyControllerTest                 | 10           |
| **Total across these three classes** | **53**       |

These are the results for the three listed test classes, not a claim that the entire project contains only 53 tests.

The complete Maven build also passed its verification and coverage quality gate.

## **12. Known Testing Limitations**

The following scenarios are not established as comprehensively tested by the current Day 15 test results:

- High-volume concurrent transaction processing.
- Full historical OOS replay.
- Request idempotency and duplicate-request handling.
- Reversal and compensating transaction processing.
- Maker-checker approval workflows.
- Permission-based authorization.
- Asynchronous event delivery and outbox reliability.
- Production-scale performance testing.

These capabilities will be considered within their relevant assignments in the existing roadmap.

## **13. Day 15 Acceptance Criteria**

| Acceptance criterion     | Expected outcome                                |
| ------------------------ | ----------------------------------------------- |
| MTA processing           | Successfully updates an active policy period    |
| Renewal processing       | Expires the old period and creates a new period |
| Cancellation processing  | Changes active period to CANCELLED              |
| Reinstatement processing | Reactivates an eligible cancelled period        |
| OOS processing           | Applies controlled out-of-sequence adjustment   |
| Transaction history      | Persists transaction records                    |
| Snapshot history         | Captures BEFORE and AFTER states                |
| Period versioning        | Maintains sequential versions per period        |
| Database integrity       | Enforces defined constraints                    |
| Atomic processing        | Uses transactional service boundaries           |
| Automated testing        | Unit, integration and controller tests pass     |
| Build verification       | Maven verification and JaCoCo quality gate pass |

## **14. Summary**

Day 15 establishes the transaction-processing foundation of the Insurance Policy Management System.

The testing strategy validates the five supported policy transactions, their business rules, policy-period changes, transaction history and version snapshots.

The successful Maven verification and JaCoCo quality gate provide evidence that the implemented changes passed the project's configured automated checks.

The implementation is now ready for the next stage of the agreed 30-day roadmap.