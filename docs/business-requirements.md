# Business Requirements --- Insurance Policy Management System

**Project:** 30 Day Insurance Project\
**Version:** 1.0\
**Status:** Learning-project baseline; business rules require
stakeholder validation

## 1. Purpose

Build a lightweight, real-world Insurance Policy Management System (PMS)
that supports the initial New Business journey: capture an insurance
application, calculate an indicative premium, submit it for
underwriting, record an underwriting decision, and prepare an approved
application for policy issuance.

The project is intended to demonstrate end-to-end software delivery
using Java, Spring Boot, REST APIs, persistence, validation, testing,
Git, and documentation while using free tools and services.

## 2. Business Objectives

-   Standardize and digitize the new-business application process.
-   Reduce incomplete or invalid applications through validation.
-   Provide agents with visibility into application status.
-   Enable underwriters to review applications and record decisions.
-   Calculate premiums consistently using approved rating rules.
-   Maintain traceable records of important business actions.
-   Establish a foundation for later policy transactions such as
    endorsements (MTA), renewals, cancellations, and reinstatements.

## 3. Scope

### In scope --- initial release

-   Create and maintain a draft application.
-   Capture customer, product, coverage, and policy-term information.
-   Validate required application data.
-   Generate a unique application reference.
-   Calculate and display a premium based on configured sample rating
    rules.
-   Submit an application for underwriting.
-   View an application and search/list applications with basic filters.
-   Underwriter review, request for information, approval, and
    rejection.
-   Record application status history and audit details.
-   Prepare approved applications for a future issuance workflow.

### Out of scope --- initial release

-   Production insurance rating or actuarial models.
-   Real payment gateway integration.
-   Binding coverage or issuing legally valid insurance contracts.
-   Claims management.
-   Reinsurance, commissions, tax filing, and regulatory reporting.
-   Full customer identity verification or external KYC integrations.
-   Multi-product configuration portal.
-   MTA, renewals, cancellations, reinstatements, and out-of-sequence
    transactions as implemented features. These are future extensions.

## 4. Business Actors

  -----------------------------------------------------------------------
  Actor                               Business responsibility
  ----------------------------------- -----------------------------------
  Customer                            Requests insurance coverage and
                                      provides accurate information.

  Agent                               Creates applications, maintains
                                      drafts, submits applications, and
                                      responds to information requests.

  Underwriter                         Reviews submitted applications,
                                      requests additional information,
                                      and approves or rejects within
                                      authority.

  Policy Administrator                Supports approved applications and
                                      policy issuance/administration.

  Payment Service                     Represents payment processing;
                                      integration is not part of the
                                      initial release.

  Notification Service                Represents delivery of status
                                      notifications; initial
                                      implementation may use logs or a
                                      mock.

  System                              Validates data, generates
                                      references, calculates configured
                                      premiums, records status and audit
                                      events.
  -----------------------------------------------------------------------

## 5. Business Process --- New Business

1.  Agent creates a draft application for a customer and insurance
    product.
2.  System assigns a unique application reference.
3.  Agent enters coverage, term, and required customer details.
4.  System validates the application and calculates an indicative
    premium.
5.  Agent submits the application.
6.  Underwriter begins review.
7.  Underwriter may request information, approve, or reject.
8.  Agent supplies requested information and resubmits where applicable.
9.  An approved application proceeds to a separate issuance/payment
    workflow.
10. The system records key actions and status changes for traceability.

**Important distinction:** An application is not an issued policy.
Approval is an underwriting decision; policy issuance and activation
occur only after their own business preconditions are satisfied.

## 6. Business Rules

-   Each application must have a unique application reference.
-   An application must be in DRAFT before initial submission.
-   Required information must be valid before submission.
-   Premium calculation must use the selected product, coverage, term,
    and configured rating factors.
-   The premium formula and rating factors are sample project rules
    until approved by a business stakeholder.
-   Only an authorized underwriter may record an underwriting decision.
-   Rejection must include a reason.
-   A request for additional information must include the requested
    information or reason.
-   Status changes must follow the defined lifecycle.
-   Every important status change must be auditable.
-   Duplicate applications may be flagged based on customer and product;
    duplicate detection should not automatically reject without an
    agreed business rule.
-   Approval does not automatically mean payment received, policy
    issued, or coverage active.

## 7. Assumptions and Dependencies

-   Initial implementation uses sample insurance products and rating
    data.
-   Authentication/authorization may begin with a documented role model
    or development-only configuration.
-   External payment and notification systems are mocked or represented
    by interfaces.
-   Stakeholders must confirm product-specific fields, rating formulas,
    underwriting rules, and issuance requirements before production use.

## 8. Success Criteria

-   A user can create, retrieve, and list applications through
    documented APIs.
-   Valid applications can be submitted and move through permitted
    underwriting states.
-   Invalid data and invalid state transitions are rejected with clear
    errors.
-   Premium calculations are repeatable for the same inputs and rating
    configuration.
-   Status history is retained and queryable.
-   Automated tests cover core business rules and API behavior.
-   The project can be built and run locally using free tools.

## 9. Glossary

  -----------------------------------------------------------------------
  Term                                Meaning
  ----------------------------------- -----------------------------------
  Application                         A request for insurance that has
                                      not yet become an issued policy.

  Application reference               Unique identifier used to track the
                                      application.

  Underwriting                        Risk assessment and decision
                                      process for an application.

  Premium                             Price calculated for the requested
                                      insurance coverage.

  Policy issuance                     Formal creation of the insurance
                                      policy after required conditions
                                      are met.

  Policy status                       Lifecycle state of an issued
                                      policy, distinct from application
                                      status.
  -----------------------------------------------------------------------
