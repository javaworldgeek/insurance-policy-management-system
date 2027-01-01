# Day 16 – Testing and Verification

## 1. Overview
Day 16 testing covers payment recording, collection-result processing, idempotency, payment allocation and reversal, premium-credit allocation and reversal, and concurrency protection.

## 2. Test Technology
| Technology | Purpose |
|---|---|
| JUnit 6 | Test execution |
| Mockito 5 | Mock-based unit and controller tests |
| Spring Boot Test | Application/integration test support |
| Testcontainers 2.0.5 | PostgreSQL integration tests |
| PostgreSQL 16 | Database behaviour |
| JaCoCo 0.8.13 | Coverage measurement |
| Maven Wrapper 3.10.2 | Build and test execution |

## 3. Testing Strategy
| Level | Focus |
|---|---|
| Unit | Service rules, validation and orchestration |
| Controller | Request handling, service delegation and responses |
| Integration | PostgreSQL persistence and transaction behaviour |
| Idempotency integration | Key uniqueness, request-hash matching and replay/conflict behaviour |
| Concurrency integration | Competing reversal requests and balance protection |
| Full build | Compilation, tests and configured quality gates |

## 4. Test Classes and Coverage

| Test class | Recorded tests | Focus |
|---|---:|---|
| `PaymentServiceTest` | 17 | Payment service behaviour |
| `PaymentControllerTest` | 21 | Payment controller |
| `IdempotencyServiceTest` | 9 | Idempotency service |
| `IdempotencyIntegrationTest` | 6 | Database-backed idempotency |
| `PaymentAllocationServiceTest` | 9 | Payment allocation service |
| `PaymentAllocationReversalServiceTest` | 9 | Payment allocation reversal |
| `PremiumCreditAllocationServiceTest` | 10 | Premium-credit allocation |
| `PremiumCreditAllocationReversalServiceTest` | 12 | Premium-credit reversal |
| `PremiumCreditControllerTest` | 11 | Premium-credit controller |
| `GlobalExceptionHandlerTest` | 7 | Exception handling |

`PaymentAllocationIntegrationTest` verifies payment allocation and partial reversal against PostgreSQL. It includes a representative scenario allocating 600.00 against a 1,000.00 obligation, reversing 200.00 and checking the resulting outstanding and available amounts. The original allocation remains unchanged and the reversal is a separate entry.

## 5. Concurrency Verification
`PaymentAllocationConcurrencyIntegrationTest` tests competing reversals against one original allocation using PostgreSQL-backed integration testing.

Representative scenario: two concurrent reversal attempts of 400.00 against an original allocation of 600.00.

Expected invariant:
- One reversal succeeds.
- The competing reversal is rejected.
- Exactly one reversal row is created.
- The original allocation remains unchanged.
- Remaining reversible amount is 200.00.

The concurrency test was reported as passing in five consecutive runs during implementation.

## 6. Regression Coverage
`PolicyApplicationServiceTest` and `PolicyApplicationIntegrationTest` were reported with 16 tests passing after removal of an unused repository locking method. This is related regression coverage, not payment-module test coverage.

## 7. Verification Evidence
During implementation:
- An earlier full Maven test run reported 345 tests passing.
- A full `clean verify` passed after correcting a UTF-8 BOM issue in a Java source file.
- JaCoCo coverage checks passed in that successful verification run.
- Focused policy-application tests passed 16/16 after the unused repository method was removed.
- Payment allocation concurrency integration testing passed five consecutive runs.

These are recorded implementation results. Run the current `develop` branch build again before treating them as final post-merge verification evidence.

## 8. Recommended Local Verification
From the project root:
```powershell
.\mvnw.cmd clean verify
```

Review the Maven build result, total tests/failures/errors/skips, JaCoCo report and configured coverage checks.

Check the working tree:
```powershell
git status --short
```

## 9. Financial Invariants
1. Payment allocation must not exceed eligible payment amount or obligation balance.
2. Reversal must not exceed remaining reversible amount.
3. Original allocation entries remain unchanged.
4. Reversal entries reference original allocations.
5. Concurrent reversals must not collectively exceed the original allocation.
6. A completed idempotent request with the same payload can replay its result.
7. Reusing an idempotency key with a different payload must not create another payment.
8. Premium-credit allocation must not exceed available credit or eligible outstanding charge balance.

## 10. Documentation Discipline
Class-level counts are implementation notes and are not a substitute for the latest Maven Surefire summary. Aggregate test counts can change as tests evolve. Update this document using the latest build output when recording final verification.
