# Policy and Application Lifecycle

**Project:** 30 Day Insurance Project\
**Document:** Policy and Application Lifecycle\
**Version:** 2.1\
**Status:** Updated reference --- implemented behaviour and proposed
design are explicitly distinguished\
**Last updated:** 22 December 2026

------------------------------------------------------------------------

## 1. Purpose

This document describes the lifecycle of an insurance application and
the lifecycle of an issued policy in the Insurance Policy Management
System (IPMS).

It is the consolidated lifecycle reference for application intake,
review and decisioning; New Business and policy issuance; policy
identity and policy periods; policy period statuses; MTA, renewal,
cancellation, reinstatement and OOS; transaction records and version
snapshots; effective dates and transaction dates; data consistency;
audit and authorization expectations; and future lifecycle capabilities.

The document uses three labels:

-   **Implemented:** behaviour present in the current Day 14 / Day 15
    implementation.
-   **Proposed:** a business or architectural design that is not yet
    implemented.
-   **Roadmap:** functionality assigned to a later day in the agreed
    30-day project.

The implementation roadmap remains the source of truth for delivery
sequencing.

## 2. Lifecycle at a Glance

An insurance application and an issued policy are different domain
concepts.

``` text
Application
    |
    v
Draft -> Submitted -> Under Review
                         |
             +-----------+-----------+
             |                       |
             v                       v
     Information Required         Rejected
             |
             v
        Resubmitted
             |
             v
        Under Review
             |
             v
          Approved
             |
             v
    New Business / Issuance
             |
             v
           Policy
             |
             v
        Policy Period
             |
     +-------+---------+----------------+
     |                 |                |
     v                 v                v
    MTA              Renewal        Cancellation
     |                 |                |
     v                 v                v
   Active       New Active Period   Cancelled
                       |                |
                       v                v
                Previous Period    Reinstatement
                   Expired               |
                                         v
                                       Active
```

This is a conceptual view. It does not mean every application status,
approval workflow or issuance stage shown above is implemented in the
current code.

## 3. Key Domain Distinctions

### 3.1 Insurance application

An insurance application is a request for insurance coverage that is
being evaluated. It contains information required for underwriting and
New Business processing.

### 3.2 Issued policy

An issued policy represents the insurance contract created after
applicable underwriting and issuance requirements are satisfied.

### 3.3 Policy period

A policy period represents a specific term of coverage under a policy. A
policy may have multiple policy periods over time, normally as a result
of renewal.

### 3.4 Policy transaction

A policy transaction represents a business operation performed against a
policy period, such as an MTA, renewal, cancellation, reinstatement or
OOS adjustment.

### 3.5 Policy version

A policy version stores a snapshot of policy-period state. The Day 15
implementation uses snapshots to preserve the state immediately before
and after supported transactions.

### 3.6 Domain responsibility summary

  -----------------------------------------------------------------------
  Domain object                       Responsibility
  ----------------------------------- -----------------------------------
  Application                         Represents the request for
                                      insurance and its evaluation

  Policy                              Represents the persistent policy
                                      identity

  PolicyPeriod                        Represents one coverage term under
                                      a policy

  PolicyTransaction                   Records a transaction performed
                                      against a policy period

  PolicyVersion                       Stores a versioned snapshot of
                                      policy-period state
  -----------------------------------------------------------------------

The policy identity remains stable across renewal. The policy period
changes as the policy moves through successive terms.

## 4. Application Lifecycle

> **Status: Proposed lifecycle reference.** Do not interpret every
> status and transition in this section as implemented functionality
> unless confirmed by the relevant application code and roadmap
> assignment.

### 4.1 Application statuses

  -----------------------------------------------------------------------
  Status                              Meaning
  ----------------------------------- -----------------------------------
  `DRAFT`                             Application is being prepared and
                                      may be edited by an authorized
                                      agent.

  `SUBMITTED`                         Agent has submitted the application
                                      for processing.

  `UNDER_REVIEW`                      Underwriter is assessing the
                                      application.

  `INFORMATION_REQUIRED`              Underwriter has requested
                                      additional information.

  `APPROVED`                          Underwriting decision is approved;
                                      issuance may follow.

  `REJECTED`                          Underwriting decision is declined.

  `WITHDRAWN`                         Application has been withdrawn
                                      according to business rules.
  -----------------------------------------------------------------------

`APPROVED`, `REJECTED` and `WITHDRAWN` are terminal for the ordinary
application flow. Reopening or reconsideration should be a separately
authorized workflow.

### 4.2 Application transition matrix

  ----------------------------------------------------------------------------------------
  Current status           Requested status         Actor                Conditions
  ------------------------ ------------------------ -------------------- -----------------
  `DRAFT`                  `SUBMITTED`              Agent                Required fields
                                                                         are valid;
                                                                         premium is
                                                                         calculated where
                                                                         required.

  `DRAFT`                  `WITHDRAWN`              Agent/System         Withdrawal is
                                                                         permitted and any
                                                                         required reason
                                                                         is recorded.

  `SUBMITTED`              `UNDER_REVIEW`           Underwriter/System   Application is
                                                                         available for
                                                                         review.

  `SUBMITTED`              `WITHDRAWN`              Agent/System         Withdrawal policy
                                                                         permits it.

  `UNDER_REVIEW`           `INFORMATION_REQUIRED`   Underwriter          Information
                                                                         request and
                                                                         reason are
                                                                         recorded.

  `UNDER_REVIEW`           `APPROVED`               Underwriter          Risk and business
                                                                         rules pass;
                                                                         authority is
                                                                         verified.

  `UNDER_REVIEW`           `REJECTED`               Underwriter          Rejection reason
                                                                         is recorded;
                                                                         authority is
                                                                         verified.

  `INFORMATION_REQUIRED`   `SUBMITTED`              Agent                Requested
                                                                         information is
                                                                         supplied and
                                                                         validations pass.

  `APPROVED`               `PENDING_ISSUANCE`       Policy Admin/System  Issuance begins
                                                                         and prerequisites
                                                                         are satisfied.
  ----------------------------------------------------------------------------------------

Any transition not listed above should be rejected unless a separately
documented business workflow authorizes it.

### 4.3 Application and issuance boundary

Application approval is not the same as policy issuance. An approved
application may proceed to New Business processing, but approval alone
must not be treated as proof that an active insurance contract exists.

**Day 14:** the project implemented the New Business foundation. The
application lifecycle above remains a reference for the broader business
process and should not be used to infer unimplemented application
workflow endpoints or statuses.

## 5. New Business and Policy Issuance

**Implemented foundation: Day 14 --- New Business.**

New Business establishes the initial policy and policy-period records
from an eligible New Business request.

At a domain level, the resulting issued policy has:

-   A persistent policy identity and policy number.
-   An initial policy period.
-   A term number.
-   A start date and end date.
-   Premium and coverage information.
-   An initial policy-period status.
-   An initial version snapshot.

The Day 15 transaction model treats the policy identity and its coverage
period as separate concepts.

The exact issuance eligibility, underwriting decision workflow, payment
gating and full application status transition process should be
documented against their respective implementation assignments. This
document does not claim that all proposed application states or issuance
stages are implemented.

## 6. Policy and Policy Period Model

### 6.1 Policy identity

A policy represents the persistent identity of an insurance contract.
Its policy number remains associated with the same policy identity when
the policy is renewed.

  Attribute        Example
  ---------------- ----------------------------
  Policy number    `POL-2026-000001`
  Policy ID        UUID
  Policy periods   One or more coverage terms

### 6.2 Policy periods

A policy period represents one coverage term.

  Policy number         Term number Start date   End date     Status
  ------------------- ------------- ------------ ------------ -----------
  `POL-2026-000001`               1 2027-01-01   2027-12-31   `EXPIRED`
  `POL-2026-000001`               2 2028-01-01   2028-12-31   `ACTIVE`

This illustrates the renewal data model; it does not assert that these
particular periods exist in the database.

### 6.3 Domain relationship

``` text
Policy
  |
  | 1
  |----------------------*
                         |
                    PolicyPeriod
                         |
             +-----------+-----------+
             |                       |
             | 1                     | 1
             |                       |
             *                       *
      PolicyTransaction         PolicyVersion
```

-   One policy can have multiple policy periods.
-   A policy period can have multiple policy transactions.
-   A policy period can have multiple policy versions.
-   A transaction identifies its source period and may identify a
    resulting period.
-   A version belongs to a specific policy period and may be associated
    with a transaction.

### 6.4 Policy versus policy period

Do not treat a policy and a policy period as interchangeable.

-   A renewal does not create a new policy identity.
-   A renewal does create a new policy period.
-   An MTA changes the current period; it does not create a new period.
-   Cancellation and reinstatement change the status of the relevant
    period in the current Day 15 implementation.

## 7. Implemented Policy Period Statuses

**Implemented in the Day 15 policy-period model:**

  -----------------------------------------------------------------------
  Status                              Meaning
  ----------------------------------- -----------------------------------
  `ACTIVE`                            The policy period is active.

  `EXPIRED`                           The policy period has expired or
                                      has been superseded by a renewal.

  `CANCELLED`                         The policy period has been
                                      cancelled.

  `LAPSED`                            A status represented in the model
                                      for lapse-related lifecycle
                                      handling.
  -----------------------------------------------------------------------

`LAPSED` is present in the status model, but automated lapse detection
and lapse processing are not part of the Day 15 transaction
implementation.

### 7.1 Implemented transitions

  -----------------------------------------------------------------------
  Current period status   Operation               Result
  ----------------------- ----------------------- -----------------------
  `ACTIVE`                MTA                     Same period remains
                                                  `ACTIVE`.

  `ACTIVE`                Renewal                 Existing period becomes
                                                  `EXPIRED`; a new period
                                                  is created as `ACTIVE`.

  `ACTIVE`                Cancellation            Same period becomes
                                                  `CANCELLED`.

  `CANCELLED`             Reinstatement           Same period becomes
                                                  `ACTIVE`.
  -----------------------------------------------------------------------

The current implementation does not use a separate `REINSTATED`
policy-period status.

### 7.2 Distinction from the earlier proposed model

The earlier lifecycle proposal listed statuses such as
`PENDING_ISSUANCE`, `PENDING_PAYMENT`, `REINSTATED`, `RENEWAL_PENDING`
and `RENEWED`. Those values describe possible broader business workflow
states. They must not be confused with the current Day 15 policy-period
status model.

-   `REINSTATED` is not the resulting policy-period status in the
    current implementation.
-   `RENEWED` is not used as the old period's status after renewal.
-   Renewal is represented by expiring the old period and creating a new
    active period.
-   Payment-related statuses are not established by the Day 15
    transaction implementation.

## 8. Policy Transactions

**Implemented in Day 15:** five transaction operations are supported.

  -----------------------------------------------------------------------
  Transaction             Purpose                 Policy-period behaviour
  ----------------------- ----------------------- -----------------------
  MTA                     Mid-Term Adjustment     Updates the existing
                                                  active period.

  Renewal                 Creates the next        Expires the existing
                          coverage term.          period and creates a
                                                  new active period.

  Cancellation            Cancels an active       Changes the period
                          period.                 status to `CANCELLED`.

  Reinstatement           Restores a cancelled    Changes the same period
                          period.                 back to `ACTIVE`.

  OOS                     Out of Sequence         Applies a permitted
                          adjustment.             adjustment after
                                                  checking for later
                                                  completed transactions.
  -----------------------------------------------------------------------

### 8.1 Mid-Term Adjustment (MTA)

MTA changes selected policy attributes during an active policy period
without creating a new period.

Supported revised values:

-   Premium.
-   Coverage amount.

Business validations in the current implementation:

1.  The policy must exist.
2.  An active policy period must exist.
3.  The effective date must fall within the policy period.
4.  At least one revised premium or coverage amount must be supplied.
5.  A transaction reason must be provided.

The transaction records the source and resulting period as the same
period. The period remains `ACTIVE`.

### 8.2 Renewal

Renewal creates the next policy period under the same policy identity.

Business validations in the current implementation:

1.  The policy must exist.
2.  An active policy period must exist.
3.  The active period must be the latest term.
4.  The renewal effective date must be exactly one day after the current
    period's end date.
5.  The new end date must be after the renewal effective date.
6.  Revised premium and coverage values are supplied in the renewal
    request.
7.  A transaction reason must be provided.

Processing behaviour:

1.  Capture the existing period's BEFORE snapshot.
2.  Mark the existing period `EXPIRED`.
3.  Capture the existing period's AFTER snapshot.
4.  Create the next term under the same policy identity.
5.  Set the new period to `ACTIVE`.
6.  Create the new period's `INITIAL` snapshot.
7.  Complete the renewal transaction and link its resulting period.

The new period starts its own version sequence at version 1.

### 8.3 Cancellation

Cancellation terminates an active policy period.

Business validations in the current implementation:

1.  The policy must exist.
2.  An active policy period must exist.
3.  The cancellation effective date must fall within the policy period.
4.  A transaction reason must be provided.

Processing changes the period status to `CANCELLED` and records BEFORE
and AFTER snapshots.

Refund calculations, pro-rata adjustments, short-rate calculations,
notices and jurisdiction-specific cancellation rules are not claimed as
part of the Day 15 implementation.

### 8.4 Reinstatement

Reinstatement restores a cancelled policy period.

Business validations in the current implementation:

1.  The policy must exist.
2.  A cancelled policy period must exist.
3.  Another active period must not already exist.
4.  The reinstatement effective date must fall within the original
    policy period.
5.  A transaction reason must be provided.

Processing changes the same period from `CANCELLED` to `ACTIVE` and
records BEFORE and AFTER snapshots.

The current implementation does not change the original period dates,
premium or coverage amount during reinstatement.

Additional eligibility checks, approval requirements, payment conditions
and underwriting rules remain future business enhancements.

### 8.5 Out of Sequence (OOS)

OOS processing supports a policy adjustment whose effective date may
precede a later completed transaction.

The current implementation performs controlled conflict detection.

Business validations include:

1.  The policy must exist.
2.  An active policy period must exist.
3.  The effective date must fall within the period.
4.  A transaction reason must be provided.
5.  At least one revised premium or coverage amount must be supplied.
6.  No later completed transaction may exist on the same source period.

If a later completed transaction exists, the OOS request is rejected
before an OOS transaction or snapshots are created.

**Important limitation:** the current implementation does not replay
transactions, reconstruct historical policy state, recalculate
subsequent transactions or rewrite transaction history. It performs
conflict detection only.

## 9. Policy Transaction Lifecycle

### 9.1 Transaction statuses

  Status        Meaning
  ------------- --------------------------------------------------------
  `PENDING`     Transaction has been created but is not yet completed.
  `COMPLETED`   Transaction processing completed successfully.
  `REJECTED`    Transaction was rejected.

### 9.2 Current synchronous processing

In Day 15, supported transactions are processed synchronously inside a
database transaction.

``` text
Receive request
      |
      v
Validate request and policy
      |
      v
Lock relevant policy period
      |
      v
Validate business conditions
      |
      v
Create transaction record
      |
      v
Capture BEFORE snapshot
      |
      v
Apply policy-period change
      |
      v
Persist changed period
      |
      v
Capture AFTER snapshot
      |
      v
Mark transaction COMPLETED
      |
      v
Commit database transaction
```

A persisted asynchronous pending workflow is not implemented in Day 15.

### 9.3 Atomicity and rollback

The transaction record, policy-period changes and version snapshots are
processed within the same database transaction.

If processing fails, the database transaction rolls back. The intention
is to avoid partial updates, such as a policy period being changed
without its corresponding snapshots, a transaction being marked
completed when the policy change failed, or a renewal creating a new
period while failing to expire the old period.

The use of `saveAndFlush()` sends pending SQL changes to the database
within the current transaction. It does not independently commit the
transaction.

### 9.4 Transaction identifiers

The current implementation generates transaction numbers using
operation-specific prefixes:

  Transaction     Prefix
  --------------- --------
  MTA             `MTA-`
  Renewal         `REN-`
  Cancellation    `CAN-`
  Reinstatement   `REI-`
  OOS             `OOS-`

The suffix is generated using a UUID.

## 10. Effective Date and Transaction Date

Insurance transactions must distinguish the date on which a business
change takes effect from the date on which the system processes it.

  -----------------------------------------------------------------------
  Date                                Meaning
  ----------------------------------- -----------------------------------
  Effective date                      Date from which the business change
                                      applies to the policy.

  Transaction date                    Date on which the transaction is
                                      processed and recorded.
  -----------------------------------------------------------------------

Example:

  Attribute          Value
  ------------------ ------------
  Transaction date   2027-05-15
  Effective date     2027-04-01

The change is processed on 15 May but applies from 1 April, subject to
transaction-specific validation.

The Day 15 implementation stores these dates separately.

A complete business-date framework---including business calendars,
controlled backdating, holiday handling and operational date
control---is not part of Day 15.

## 11. Policy Versioning and Snapshot History

### 11.1 Purpose

Snapshots preserve the state of a policy period around a transaction.
They provide a record of what the period looked like before and after
supported changes.

### 11.2 Snapshot types

  Snapshot type   Purpose
  --------------- -----------------------------------------
  `INITIAL`       Initial state of a policy period.
  `BEFORE`        State immediately before a transaction.
  `AFTER`         State immediately after a transaction.

### 11.3 Snapshot attributes

The current Day 15 snapshot includes:

-   Policy ID.
-   Policy number.
-   Term number.
-   Start date.
-   End date.
-   Premium.
-   Coverage amount.
-   Status.
-   Issued date (`issuedAt`).

Snapshots are stored as JSONB.

### 11.4 Version numbering

Version numbers are maintained independently for each policy period.

  Policy period     Version Type
  --------------- --------- -----------
  Term 1                  1 `INITIAL`
  Term 1                  2 `BEFORE`
  Term 1                  3 `AFTER`
  Term 1                  4 `BEFORE`
  Term 1                  5 `AFTER`
  Term 2                  1 `INITIAL`

A renewal creates a new period with its own initial version. The
previous period retains its existing snapshots.

### 11.5 Current limitations

Snapshots are state evidence, not a complete event-sourcing
implementation.

The current implementation does not provide:

-   Full historical transaction replay.
-   Automatic reconstruction of policy state at an arbitrary past date.
-   OOS replay and recalculation.
-   A complete append-only actor audit trail.
-   A general-purpose policy correction or reversal engine.

## 12. Concurrency and Database Consistency

### 12.1 Policy-period locking

The policy-period repository provides a pessimistic write-locking query
for transaction processing.

The service uses this lock when retrieving a period for modification.
This helps prevent two concurrent transactions from independently
modifying the same period based on stale state.

### 12.2 Transaction boundaries

The Day 15 transaction service methods use `@Transactional`.

Policy-period updates, transaction records and version snapshots
participate in the same database transaction.

### 12.3 Database constraints

The database schema provides integrity controls for the policy-period
and transaction model, including applicable:

-   Primary and foreign keys.
-   Unique policy/term relationships.
-   Unique transaction numbers.
-   Unique period/version relationships.
-   Valid status and snapshot-type checks.
-   Period date and amount checks.
-   Active-period uniqueness protection.

The database remains the final integrity boundary; service validations
alone are not sufficient to protect against every concurrent or invalid
write.

## 13. Validation and Error Behaviour

Before a policy transaction is applied, the service validates the
policy, relevant period, request fields and transaction-specific
business conditions.

Examples include:

-   MTA requires an active period and an effective date within that
    period.
-   Renewal requires the next sequential term and a contiguous effective
    date.
-   Cancellation requires an active period.
-   Reinstatement requires a cancelled period and no existing active
    period.
-   OOS rejects when a later completed transaction exists on the same
    source period.

Invalid operations must not leave partial policy changes or partial
version history.

The service's transaction boundary provides rollback when an exception
causes processing to fail.

The precise HTTP error response and status-code contract is governed by
the controller and global exception handling implementation; this
document does not define an unverified error payload.

## 14. Audit, Authorization and Maker-Checker Expectations

### 14.1 Current implementation

Day 15 records transaction information and policy-period snapshots.

The current service uses `SYSTEM` as the transaction creator. This is a
technical placeholder and is not equivalent to authenticated user
attribution.

Day 15 does not implement a complete:

-   Actor identity and role audit.
-   Permission-based transaction authorization.
-   Maker-checker approval workflow.
-   Append-only business audit event stream.
-   Correlation ID and end-to-end audit correlation framework.

### 14.2 Future expectations

A more complete enterprise lifecycle should record, where applicable:

-   Policy and policy-period identifiers.
-   Transaction identifier and transaction type.
-   Previous and resulting state.
-   Actor identifier and role.
-   Event timestamp.
-   Effective date and transaction date.
-   Reason or decision note.
-   Correlation/request identifier.
-   Approval and authorization details.

Ordinary users should not silently rewrite completed transaction
history. Corrections should be represented through separately authorized
business operations.

These enhancements must be introduced through the appropriate roadmap
assignments rather than being treated as already implemented.

## 15. Proposed Future Lifecycle Capabilities

The following are broader insurance-platform capabilities. Their
presence in this reference does not mean they are part of Day 15.

  -----------------------------------------------------------------------
  Capability              Purpose                 Project alignment
  ----------------------- ----------------------- -----------------------
  Payment and idempotency Prevent duplicate       Day 16
                          payment or transaction
                          processing and manage
                          payment lifecycle

  Reversals and           Correct completed       Day 16
  compensating            transactions without
  transactions            deleting history

  Configurable workflow   Manage configurable     Day 17
                          business process stages
                          and transitions

  Rule engine             Externalize             Day 18
                          configurable business
                          validations and
                          decisions

  Premium calculation and Centralize rating and   Day 19
  underwriting            underwriting decisions

  Hybrid asynchronous     Reliably coordinate     Day 20
  processing and outbox   database changes and
                          asynchronous work

  Kafka integration       Publish and consume     Day 21
                          domain events

  Execution logs and      Improve operational     Day 22
  expanded audit          traceability and audit

  Database migration      Version and deploy      Day 25
  management              schema changes through
                          controlled migrations

  Product and             Control coverage        Future roadmap
  state-specific coverage availability by product consideration
  configuration           and jurisdiction
  -----------------------------------------------------------------------

The agreed 30-day roadmap must not be reordered or expanded by this
document. Any change to the roadmap requires discussion and approval.

## 16. Implementation Status Summary

  -----------------------------------------------------------------------
  Area                                Current status
  ----------------------------------- -----------------------------------
  New Business foundation             Implemented in Day 14

  Policy identity and policy periods  Implemented in Day 15

  MTA                                 Implemented in Day 15

  Renewal                             Implemented in Day 15

  Cancellation                        Implemented in Day 15

  Reinstatement                       Implemented in Day 15

  OOS conflict detection              Implemented in Day 15

  Policy-period snapshots and         Implemented in Day 15
  versioning

  Transactional processing            Implemented in Day 15

  Pessimistic policy-period locking   Implemented in Day 15

  Application status workflow in      Proposed reference; not asserted as
  Section 4                           fully implemented

  Full asynchronous pending workflow  Not implemented in Day 15

  Idempotency                         Planned for Day 16

  Reversal processing                 Planned for Day 16

  Configurable workflow engine        Planned for Day 17

  Rule engine                         Planned for Day 18

  Expanded audit and execution logs   Planned for Day 22

  Flyway migration management         Planned for Day 25
  -----------------------------------------------------------------------

## 17. Architectural Principles

1.  **Separate application and policy lifecycles.** Application
    decisions and issued-policy transactions are different business
    processes.
2.  **Preserve policy identity.** Renewal creates a new policy period
    under the same policy.
3.  **Treat policy periods as first-class domain objects.** Term-level
    dates, status and history belong to the period.
4.  **Preserve transaction history.** Completed transactions must not be
    silently deleted or overwritten.
5.  **Distinguish effective date from transaction date.**
    Business-effective time and system-processing time are separate
    concepts.
6.  **Keep policy changes atomic.** Transaction records, period updates
    and snapshots must succeed or roll back together.
7.  **Control concurrent updates.** Conflicting modifications to the
    same policy period must be prevented.
8.  **Keep business rules explicit.** Transaction validations belong in
    the service/domain layer, supported by database constraints.
9.  **Introduce enterprise patterns progressively.** Idempotency,
    reversals, workflow, expanded audit, outbox and security should be
    introduced at the appropriate roadmap stages.
10. **Document implementation honestly.** Proposed capabilities must not
    be described as completed functionality.

## 18. Summary

The IPMS lifecycle distinguishes an insurance application from an issued
policy, and a policy identity from its individual coverage periods.

Day 14 establishes the New Business foundation.

Day 15 introduces the core policy transaction operations: Mid-Term
Adjustment, Renewal, Cancellation, Reinstatement and Out of Sequence
conflict detection.

A policy retains its identity across renewal, while each policy period
maintains its own term, status and version history.

The Day 15 implementation uses transactional service processing,
pessimistic locking and before/after snapshots to preserve database
consistency and transaction history.

Further enterprise capabilities will be introduced progressively through
the agreed 30-day roadmap.