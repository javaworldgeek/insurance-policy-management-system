# Database Entity Documentation
## Insurance Policy Management System

## 1. Customer

### Why the entity is required
The Customer entity represents an individual or organization seeking insurance coverage. It is required to maintain customer information centrally and avoid duplicating customer details across multiple policy applications and policies.

### Information it stores
- Customer ID
- First name
- Last name
- Date of birth
- Email address
- Phone number
- Address
- Customer type (Individual or Organization)
- Created date
- Updated date

### Relationships
- One Customer can submit multiple Policy Applications.
- One Customer can hold multiple Policies.

**Relationship:** Customer → Policy Application (One-to-Many)

**Relationship:** Customer → Policy (One-to-Many)

---

## 2. Insurance Product

### Why the entity is required
The Insurance Product entity defines the insurance products offered by the organization. It allows the system to manage different types of insurance coverage without hardcoding product information into the application.

For example:
- Motor Insurance
- Home Insurance
- Commercial Property Insurance

### Information it stores
- Product ID
- Product code
- Product name
- Product description
- Product type
- Minimum premium
- Maximum premium
- Product status (Active or Inactive)
- Created date
- Updated date

### Relationships
- One Insurance Product can be associated with multiple Policy Applications.
- One Insurance Product can be associated with multiple Policies.

**Relationship:** Insurance Product → Policy Application (One-to-Many)

**Relationship:** Insurance Product → Policy (One-to-Many)

---

## 3. Policy Application

### Why the entity is required
The Policy Application entity represents a customer's request for insurance coverage.

An application is created before a policy is issued. It allows the system to manage the application lifecycle, including submission, underwriting review, approval, rejection, and withdrawal.

This separation is important because not every application results in an issued policy.

### Information it stores
- Application ID
- Application number
- Customer ID
- Product ID
- Application status
- Requested start date
- Requested end date
- Requested coverage amount
- Applicant remarks
- Submission date
- Created date
- Updated date

### Relationships
- Each Policy Application belongs to one Customer.
- Each Policy Application is associated with one Insurance Product.
- One Policy Application may result in one Policy.
- One Policy Application can have multiple Application Status History records.

**Relationship:** Customer → Policy Application (One-to-Many)

**Relationship:** Insurance Product → Policy Application (One-to-Many)

**Relationship:** Policy Application → Policy (One-to-One, optional until issuance)

**Relationship:** Policy Application → Application Status History (One-to-Many)

---

## 4. Policy

### Why the entity is required
The Policy entity represents an officially issued insurance contract.

It is created only after the application has completed the required approval process and the policy issuance conditions have been satisfied.

The Policy entity is required to manage active coverage, policy details, premium information, and future policy transactions such as renewals, cancellations, and endorsements.

### Information it stores
- Policy ID
- Policy number
- Application ID
- Customer ID
- Product ID
- Policy status
- Policy start date
- Policy end date
- Premium amount
- Coverage amount
- Policy issuance date
- Created date
- Updated date

### Relationships
- Each Policy belongs to one Customer.
- Each Policy is associated with one Insurance Product.
- Each Policy may originate from one approved Policy Application.

**Relationship:** Customer → Policy (One-to-Many)

**Relationship:** Insurance Product → Policy (One-to-Many)

**Relationship:** Policy Application → Policy (One-to-One, optional from the application's perspective)

---

## 5. Application Status History

### Why the entity is required
The Application Status History entity maintains an audit trail of changes in a policy application's status.

It helps the organization understand the application's journey and provides transparency during underwriting, operational reviews, and audits.

Instead of storing only the current status, the system records every important status transition.

For example:

Submitted → Under Review → Approved → Policy Issued

### Information it stores
- Status History ID
- Application ID
- Previous status
- New status
- Changed by
- Change remarks
- Changed date and time

### Relationships
- Each Application Status History record belongs to one Policy Application.
- One Policy Application can have multiple status history records.

**Relationship:** Policy Application → Application Status History (One-to-Many)

---

## Summary of Entity Relationships

| Entity | Relationship | Related Entity |
|---|---|---|
| Customer | One-to-Many | Policy Application |
| Customer | One-to-Many | Policy |
| Insurance Product | One-to-Many | Policy Application |
| Insurance Product | One-to-Many | Policy |
| Policy Application | One-to-One (optional) | Policy |
| Policy Application | One-to-Many | Application Status History |

## Important Design Principle

A Policy Application and a Policy are separate entities because an application represents a request for coverage, whereas a policy represents an issued insurance contract.

This separation allows the system to handle rejected, withdrawn, pending, and approved applications without incorrectly creating an insurance policy for every application.