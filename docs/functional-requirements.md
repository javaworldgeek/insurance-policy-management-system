# Functional Requirements --- Insurance Policy Management System

**Project:** 30 Day Insurance Project\
**Version:** 1.0\
**Status:** Baseline requirements for the learning-project MVP

## 1. Purpose

This document defines the system functions for the initial New Business
application workflow. Requirements are numbered for traceability to user
stories, API requirements, implementation tasks, and tests.

## 2. Functional Requirements

### FR-001 --- Create application

The system shall allow an authorized agent to create a new insurance
application by providing the customer, product, coverage, and
policy-term details.

**Acceptance checks** - Valid input creates an application. - The
application is assigned a unique reference. - The initial application
status is `DRAFT`.

### FR-002 --- Generate application reference

The system shall generate a unique application reference for each new
application.

**Acceptance checks** - The reference is not duplicated. - The reference
is returned in the create response. - The reference is used to retrieve
and track the application.

### FR-003 --- Capture customer and risk information

The system shall capture the customer and product-specific information
required for the selected insurance product.

**Acceptance checks** - Required fields are defined for the sample
product. - Data is stored with the application. - Missing required data
is reported clearly.

### FR-004 --- Calculate premium

The system shall calculate an indicative premium using the selected
product, coverage amount, policy term, and configured rating factors.

**Acceptance checks** - The calculation uses a documented sample
formula/configuration. - The result is represented as a monetary amount
with currency. - Invalid or incomplete rating inputs produce a
validation error. - The formula is replaceable when business rating
rules are introduced.

### FR-005 --- Underwrite application

The system shall allow an authorized underwriter to approve or reject an
application that is in an eligible underwriting state.

**Acceptance checks** - Only authorized underwriters can make
decisions. - A decision is allowed only from a permitted status. -
Rejection requires a reason. - The decision and timestamp are recorded.

### FR-006 --- Validate application data

The system shall validate mandatory fields and business constraints
before submission.

**Acceptance checks** - Invalid data prevents submission. - Validation
errors identify the relevant field or rule. - Valid data can proceed to
the next workflow step.

### FR-007 --- Detect potential duplicate applications

The system shall identify potential duplicate applications for the same
customer and product according to a configurable matching rule.

**Acceptance checks** - The system can flag a matching application. -
The matching reference/status is returned or logged appropriately. - The
configured rule does not silently reject an application unless that
behavior is approved.

### FR-008 --- Save and edit draft

The system shall allow an authorized agent to save an application as
`DRAFT` and edit it before submission.

**Acceptance checks** - Draft data can be saved without completing every
submission field. - Authorized users can retrieve and update a draft. -
Submitted applications cannot be edited as drafts without a defined
correction workflow.

### FR-009 --- Request additional information

The system shall allow an underwriter to request additional information
for an application under review.

**Acceptance checks** - The request includes a reason or required
information. - The application moves to `INFORMATION_REQUIRED`. - The
request is recorded in the application history. - An authorized agent
can provide the requested information and resubmit.

### FR-010 --- Maintain status audit history

The system shall record application status changes.

**Acceptance checks** - Each event records application reference,
previous status, new status, actor, timestamp, and reason where
applicable. - History is append-only for ordinary application users. - A
failed transition does not create a misleading audit event.

## 3. Supporting Functional Requirements

### FR-011 --- Retrieve application

The system shall retrieve an application by its unique reference or
identifier and return its relevant details, current status, and premium
when available.

### FR-012 --- List and search applications

The system shall provide a paginated application list with basic filters
such as status and product code.

### FR-013 --- Submit application

The system shall allow an authorized agent to submit a valid draft
application.

**Acceptance checks** - Submission requires all mandatory fields and
applicable validations. - The status changes from `DRAFT` to
`SUBMITTED`. - The submission timestamp is recorded. - Repeated
submission does not create duplicate workflow actions.

### FR-014 --- Enforce lifecycle transitions

The system shall permit only transitions defined in the policy lifecycle
specification.

**Acceptance checks** - Invalid transitions are rejected. - The
application state remains unchanged after a rejected transition. - A
clear error code and current/requested status are returned.

### FR-015 --- Prepare approved application for issuance

The system shall allow an approved application to enter a separate
issuance workflow when issuance preconditions are satisfied.

**Acceptance checks** - Approval and issuance are represented as
distinct business events. - The system does not mark a policy `ACTIVE`
merely because the application was approved. - Issuance prerequisites
are explicitly checked.

## 4. Non-Functional Requirements (Initial Baseline)

These are quality requirements rather than functional behaviors; they
are included for implementation planning.

-   **NFR-001 Security:** Protect application data and enforce
    role-based access at API boundaries.
-   **NFR-002 Reliability:** Persist successful business operations and
    avoid partial status/audit updates.
-   **NFR-003 Consistency:** Use transaction boundaries for status
    updates and audit recording.
-   **NFR-004 Maintainability:** Separate controller, service, domain,
    and persistence responsibilities.
-   **NFR-005 Testability:** Core business rules shall be covered by
    automated unit and integration tests.
-   **NFR-006 Usability:** API validation errors shall be understandable
    and structured.
-   **NFR-007 Performance:** For the local MVP, common API operations
    should respond promptly under small development workloads;
    production targets require formal sizing.

## 5. Traceability

  Requirement                      Related user story
  -------------------------------- -------------------------------
  FR-001, FR-002, FR-003, FR-008   US-001 Create application
  FR-011                           US-002 View application
  FR-004                           US-003 Calculate premium
  FR-013, FR-006                   US-004 Submit application
  FR-005, FR-009                   US-005 Underwrite application
  FR-010, FR-014                   Lifecycle and audit stories

## 6. Notes

-   The term **application** is used for the pre-issuance workflow. APIs
    may retain `/policies` as a learning assignment convention, but a
    clean domain design can use `/applications` for drafts and
    underwriting and `/policies` for issued contracts.
-   Product-specific requirements, premium formulas, and underwriting
    criteria must be validated before any production use.
