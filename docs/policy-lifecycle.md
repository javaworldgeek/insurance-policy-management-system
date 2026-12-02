# Policy and Application Lifecycle

**Project:** 30 Day Insurance Project\
**Version:** 1.0\
**Status:** Proposed workflow baseline; confirm business rules before
production

## 1. Purpose

Define application and issued-policy states, permitted transitions,
transition rules, and audit expectations for the Insurance Policy
Management System.

## 2. Key Domain Distinction

An **insurance application** is a request for coverage that is being
evaluated. An **issued policy** is the insurance contract created after
underwriting and issuance requirements are met.

Therefore: - Application approval is not the same as policy issuance. -
Application rejection is not policy cancellation. - A policy should not
become `ACTIVE` merely because an application is approved.

## 3. Application Statuses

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

`APPROVED`, `REJECTED`, and `WITHDRAWN` are terminal for the ordinary
application flow. Reopening or reconsideration should be a separately
authorized workflow.

## 4. Application Transition Matrix

  ----------------------------------------------------------------------------------------
  Current status           Requested status         Actor                Conditions
  ------------------------ ------------------------ -------------------- -----------------
  `DRAFT`                  `SUBMITTED`              Agent                Required fields
                                                                         valid; premium
                                                                         calculated where
                                                                         required.

  `DRAFT`                  `WITHDRAWN`              Agent/System         Withdrawal is
                                                                         permitted and
                                                                         reason is
                                                                         recorded if
                                                                         required.

  `SUBMITTED`              `UNDER_REVIEW`           Underwriter/System   Application is
                                                                         available for
                                                                         review.

  `SUBMITTED`              `WITHDRAWN`              Agent/System         Withdrawal policy
                                                                         permits it.

  `UNDER_REVIEW`           `INFORMATION_REQUIRED`   Underwriter          Information
                                                                         request/reason
                                                                         recorded.

  `UNDER_REVIEW`           `APPROVED`               Underwriter          Risk and business
                                                                         rules pass;
                                                                         authority is
                                                                         verified.

  `UNDER_REVIEW`           `REJECTED`               Underwriter          Rejection reason
                                                                         recorded;
                                                                         authority is
                                                                         verified.

  `INFORMATION_REQUIRED`   `SUBMITTED`              Agent                Requested
                                                                         information
                                                                         supplied and
                                                                         validations pass.

  `APPROVED`               `PENDING_ISSUANCE`       Policy Admin/System  Issuance process
                                                                         begins and
                                                                         prerequisites are
                                                                         satisfied.
  ----------------------------------------------------------------------------------------

Any transition not listed above must be rejected unless a separately
documented business workflow authorizes it.

## 5. Issued Policy Statuses

  -----------------------------------------------------------------------
  Status                              Meaning
  ----------------------------------- -----------------------------------
  `PENDING_ISSUANCE`                  Approved application is being
                                      converted into a policy record.

  `PENDING_PAYMENT`                   Required payment or billing
                                      condition is not yet satisfied.

  `ACTIVE`                            Policy has been issued and coverage
                                      is in force according to its
                                      effective date and conditions.

  `EXPIRED`                           Policy term ended without an
                                      effective renewal.

  `CANCELLED`                         Policy was cancelled under
                                      applicable rules.

  `REINSTATED`                        A cancelled/lapsed policy was
                                      reinstated through an authorized
                                      process.

  `RENEWAL_PENDING`                   Renewal processing is underway.

  `RENEWED`                           Renewal was completed and the
                                      renewed term is recorded.
  -----------------------------------------------------------------------

The exact statuses and transitions may vary by product and jurisdiction.
`REINSTATED` may be modeled as an event or status with a return to
`ACTIVE`; this MVP uses it as a distinct status for learning clarity.

## 6. Issued Policy Transition Matrix

  ----------------------------------------------------------------------------
  Current status       Requested status    Actor             Conditions
  -------------------- ------------------- ----------------- -----------------
  `PENDING_ISSUANCE`   `PENDING_PAYMENT`   System/Policy     Payment is
                                           Admin             required before
                                                             activation.

  `PENDING_ISSUANCE`   `ACTIVE`            System/Policy     Issuance and all
                                           Admin             activation
                                                             conditions are
                                                             satisfied.

  `PENDING_PAYMENT`    `ACTIVE`            System            Payment/billing
                                                             condition is
                                                             verified and
                                                             activation
                                                             conditions pass.

  `ACTIVE`             `EXPIRED`           System            Policy term has
                                                             ended and no
                                                             valid renewal
                                                             applies.

  `ACTIVE`             `CANCELLED`         Authorized        Cancellation is
                                           user/System       valid; effective
                                                             date and
                                                             financial
                                                             adjustments are
                                                             handled.

  `CANCELLED`          `REINSTATED`        Authorized        Reinstatement is
                                           user/System       permitted,
                                                             approved, and
                                                             required
                                                             conditions are
                                                             met.

  `REINSTATED`         `ACTIVE`            System/Policy     Reinstatement is
                                           Admin             finalized and
                                                             coverage state is
                                                             confirmed.

  `ACTIVE`             `RENEWAL_PENDING`   System/Policy     Renewal window
                                           Admin             and eligibility
                                                             rules are met.

  `RENEWAL_PENDING`    `RENEWED`           System/Policy     Renewal is
                                           Admin             accepted and new
                                                             term is recorded.

  `RENEWAL_PENDING`    `EXPIRED`           System            Renewal is not
                                                             completed by the
                                                             required
                                                             deadline.
  ----------------------------------------------------------------------------

## 7. Transition Validation

Before changing a status, the service shall:

1.  Verify the caller's identity and role/authority.
2.  Confirm the current status permits the requested transition.
3.  Validate business preconditions and required fields.
4.  Require reasons or supporting information where applicable.
5.  Persist the state change and audit event atomically.
6.  Prevent conflicting concurrent updates.
7.  Trigger notifications or downstream work only after the state change
    succeeds.

If a transition is invalid: - Do not modify the entity status. - Do not
create a successful-transition audit record. - Return a structured
error, commonly HTTP `409 Conflict`.

Example error:

``` json
{
  "errorCode": "INVALID_STATUS_TRANSITION",
  "message": "Application cannot be approved from DRAFT status.",
  "currentStatus": "DRAFT",
  "requestedStatus": "APPROVED"
}
```

## 8. Audit History

For each successful status change, record at least:

-   Entity/application/policy identifier
-   Previous status
-   New status
-   Actor identifier and role
-   Event timestamp (UTC)
-   Reason or decision note, when applicable
-   Correlation/request identifier, where available

Audit history should be append-only for ordinary application users.
Corrections should be represented by additional events rather than
silently rewriting historical decisions.

## 9. Implementation Guidance (Java / Spring Boot)

### Application status enum

``` java
public enum ApplicationStatus {
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    INFORMATION_REQUIRED,
    APPROVED,
    REJECTED,
    WITHDRAWN
}
```

### Design recommendations

-   Keep lifecycle rules in a domain/service component rather than
    scattering status checks across controllers.
-   Expose action-oriented endpoints such as `/submit`, `/approve`,
    `/reject`, and `/request-information`; avoid allowing clients to
    PATCH arbitrary status values.
-   Use `@Transactional` to update the application and its audit record
    together.
-   Consider optimistic locking (`@Version`) to detect concurrent edits.
-   Make repeated commands safe where practical (idempotency and
    duplicate-action protection).
-   Publish notifications after commit; a transactional outbox can be
    introduced as a later enhancement.
-   Keep application lifecycle and issued-policy lifecycle separate in
    the domain model and API.

## 10. MVP Boundary

For the 30-day learning project, implement the application lifecycle
first:

`DRAFT → SUBMITTED → UNDER_REVIEW → (INFORMATION_REQUIRED → SUBMITTED) → APPROVED or REJECTED`

Implement policy issuance and active-policy transactions as a documented
design or later milestone unless the project plan explicitly brings them
into scope.
