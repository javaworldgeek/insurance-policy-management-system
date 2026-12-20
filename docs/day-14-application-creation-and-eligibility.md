# Day 14 – Application Creation and Product Eligibility

## 1. Introduction

This document describes the New Business application creation process and product eligibility validation implemented in IPMS.

The application creation process validates customer and product information before creating a new application.

Product eligibility is implemented as a separate business service.

## 2. Application Creation API

### Endpoint

POST /api/v1/applications

### Purpose

Creates a new insurance application for an existing customer and an active insurance product.

### Request Example

```json
{
  "customerId": "10000000-0000-0000-0000-000000000001",
  "productId": "20000000-0000-0000-0000-000000000001",
  "requestedStartDate": "2027-01-01",
  "requestedCoverageAmount": 5000000.00
}
```

### Request Fields

| Field | Type | Validation |
|---|---|---|
| customerId | UUID | Required |
| productId | UUID | Required |
| requestedStartDate | LocalDate | Required |
| requestedCoverageAmount | BigDecimal | Required, greater than zero |

Coverage amount supports up to 12 integer digits and 2 decimal places.

### Response

A successful request returns HTTP 201 Created.

The response represents the newly created PolicyApplication using the existing application response contract.

The application number follows this format:

APP-YYYY-NNNNNN

Example:

APP-2026-000001

The numeric suffix is generated using a PostgreSQL sequence.

The sequence is global and is not reset annually. Gaps in sequence numbers are acceptable.

## 3. Application Creation Processing

The PolicyApplicationService coordinates the following operations:

1. Validate the incoming request.
2. Retrieve the customer using CustomerRepository.
3. Retrieve the insurance product using InsuranceProductRepository.
4. Check whether the product is active.
5. Execute product eligibility validation.
6. Retrieve the next application number sequence value.
7. Generate the application number.
8. Create the PolicyApplication entity.
9. Set the initial status to SUBMITTED.
10. Record the submission timestamp.
11. Create the initial ApplicationStatusHistory entry.
12. Persist the application and its status history.

The operation is transactional.

Application creation and initial status history are persisted together.

## 4. Application Number Generation

A PostgreSQL sequence is used for generating unique application numbers.

### Sequence

```sql
CREATE SEQUENCE IF NOT EXISTS public.application_number_seq
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;
```

### Sequence Access

The repository retrieves the next value using:

```sql
SELECT nextval('public.application_number_seq');
```

### Application Number Format

APP-YYYY-NNNNNN

Where:

- YYYY represents the calendar year used when generating the application number.
- NNNNNN represents the generated sequence value.

The sequence is not reset at the beginning of each year.

PostgreSQL sequences are not transactional in the same way as ordinary table updates. Consequently, gaps can occur when a transaction fails.

## 5. Application Status History

The application is created with the initial status SUBMITTED.

The initial status history contains:

| Field | Value |
|---|---|
| Previous Status | NULL |
| New Status | SUBMITTED |
| Changed By | SYSTEM |
| Remarks | Application submitted |

ApplicationStatusHistory maintains the status transition history.

The application entity and initial history record are persisted using the existing JPA relationship and cascading configuration.

## 6. Product Eligibility Validation

### Purpose

ProductEligibilityService determines whether an insurance product can accept the requested New Business application.

Product eligibility is separate from risk assessment.

### Validation Rules

The service validates:

1. Product active status.
2. Requested start date against product effective dates.
3. Requested coverage against minimum coverage.
4. Requested coverage against maximum coverage.

### Effective Date Validation

The requested start date must satisfy:

requestedStartDate >= effectiveFrom

When effectiveTo is configured:

requestedStartDate <= effectiveTo

Both boundaries are inclusive.

A NULL effectiveTo means that the product has no configured expiry date.

### Coverage Validation

The requested coverage must satisfy:

minimumCoverageAmount <= requestedCoverageAmount <= maximumCoverageAmount

### Illustrative Product Configuration

| Product Code | Minimum Coverage | Maximum Coverage |
|---|---:|---:|
| MOTOR-COMP | ₹1,00,000 | ₹1,00,00,000 |
| HEALTH-FAM | ₹1,00,000 | ₹50,00,000 |
| HOME-PROT | ₹5,00,000 | ₹2,00,00,000 |

These are training configuration values used in the project.

## 7. Product Eligibility vs Risk Validation

These two validations have different responsibilities.

| Product Eligibility | Risk Validation |
|---|---|
| Checks whether the product can accept the application. | Evaluates the actual insured exposure. |
| Checks active status. | Evaluates product-specific risk attributes. |
| Checks effective dates. | Evaluates vehicle, health or property risk. |
| Checks coverage limits. | Produces ACCEPTED or REFERRED in current implemented validators. |

A product can be eligible while its risk assessment still requires referral.

## 8. Exception Handling

The implementation uses dedicated exceptions for application creation and product eligibility failures.

Examples:

- CustomerNotFoundException
- InsuranceProductNotFoundException
- InactiveInsuranceProductException
- ProductEligibilityException

The GlobalExceptionHandler maps validation and business exceptions to appropriate HTTP responses.

| Condition | HTTP Status |
|---|---:|
| Successful creation | 201 |
| Customer not found | 404 |
| Product not found | 404 |
| Invalid request | 400 |
| Inactive product | 422 |
| Product eligibility failure | 422 |

## 9. Transaction Management

The application creation operation uses transactional persistence.

This ensures that the application and its initial status history are saved as one logical operation.

If persistence fails, the transaction is rolled back.

## 10. Summary

The application creation implementation establishes the entry point for the New Business process.

Product eligibility validation ensures that the requested product, coverage and start date satisfy the configured product constraints before the application is persisted.