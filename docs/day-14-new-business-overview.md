# Day 14 – New Business Implementation Overview

## 1. Introduction

Day 14 focuses on implementing the foundation of the New Business (NB) transaction in the Insurance Policy Management System (IPMS).

The objective is to establish an application creation process, validate product eligibility, and introduce product-specific risk assessment capabilities for Motor, Health, and Home insurance.

The implementation follows the existing modular Spring Boot architecture and reuses the existing domain entities wherever possible.

## 2. Objectives

The main objectives are:

- Implement New Business application creation.
- Validate customer and insurance product information.
- Generate unique application numbers.
- Maintain application status history.
- Validate product eligibility before proceeding.
- Introduce a separate Risk Assessment domain.
- Implement product-specific risk validation.
- Persist risk assessment results and supporting information.
- Support multiple risk assessment attempts for one application.
- Establish automated unit and integration testing.

## 3. New Business Transaction – High-Level Flow

The implemented foundation supports the following sequence:

1. Receive a New Business application request.
2. Validate the request data.
3. Retrieve the customer.
4. Retrieve the selected insurance product.
5. Verify product availability.
6. Validate product eligibility.
7. Generate an application number.
8. Create the application with SUBMITTED status.
9. Create initial application status history.
10. Risk assessment can subsequently be performed as a separate service operation.
11. Persist the risk assessment and product-specific details.

Risk assessment is implemented as a separate service capability. It is not yet automatically invoked by application creation.

## 4. Supported Insurance Products

The implementation supports three product categories:

| Product Code | Product |
|---|---|
| MOTOR-COMP | Motor Insurance |
| HEALTH-FAM | Family Health Insurance |
| HOME-PROT | Home Insurance |

Each product has a dedicated risk validator.

## 5. Application Lifecycle

The existing application status model includes:

- DRAFT
- SUBMITTED
- UNDER_REVIEW
- APPROVED
- ISSUED
- REJECTED
- WITHDRAWN

A successfully created New Business application receives the initial status SUBMITTED.

The application status history records the initial transition.

Risk assessment outcomes are stored separately and do not automatically change the application status.

## 6. Architectural Approach

The implementation follows a modular architecture:

- Controller layer: Handles application creation requests.
- DTO layer: Defines request and response contracts.
- Service layer: Implements business operations.
- Repository layer: Handles database persistence.
- Entity layer: Represents application and risk assessment data.
- Exception layer: Handles application and validation errors.

Risk validation uses the Strategy Pattern to select product-specific validation logic.

## 7. Risk Assessment Outcomes

The RiskAssessment domain defines three possible outcomes:

| Outcome | Meaning |
|---|---|
| ACCEPTED | Risk passes the implemented validation rules. |
| REFERRED | Risk requires further underwriting review. |
| REJECTED | Risk is declined by a validation decision. |

The current illustrative product validators produce ACCEPTED or REFERRED outcomes. They do not currently implement automatic rejection rules.

A REFERRED assessment is not an underwriting approval.

## 8. Important Architectural Decisions

### 8.1 Separate Risk Assessment Domain

Risk information is maintained separately from PolicyApplication.

This avoids adding product-specific attributes directly to the application entity.

### 8.2 Multiple Assessment Attempts

One application can have multiple risk assessment attempts.

Each attempt receives an incrementing assessment number. Previous assessment results are retained.

### 8.3 Product-Specific Detail Tables

Motor, Health, and Home risk information is stored in separate relational tables.

Health insurance supports individual insured-member records.

### 8.4 Strategy Pattern

Each product has a dedicated RiskValidator implementation.

The central RiskValidationService coordinates validation and persistence.

### 8.5 Database-Driven Rules

The current implementation uses Java-based illustrative rules.

A configurable rule engine is planned for Day 18. Database-driven underwriting configuration is not part of the current implementation.

## 9. Scope Boundaries

The following capabilities are intentionally outside Day 14:

- Configurable workflow engine.
- Configurable rule engine.
- Underwriting approval and decision management.
- Policy number generation.
- Policy issuance.
- Premium calculation.
- Asynchronous processing.
- Kafka integration.

These capabilities remain part of the subsequent project roadmap.

## 10. Technology Stack

- Java 21
- Spring Boot 4.2.0
- Spring Data JPA
- Hibernate
- PostgreSQL 16
- Maven
- JUnit
- Mockito
- Testcontainers
- Docker
- GitHub Actions

## 11. Summary

Day 14 establishes the foundation for New Business application creation and product-specific risk assessment.

The implementation separates application eligibility from risk assessment, supports multiple assessment attempts, and provides independent validation strategies for Motor, Health, and Home insurance.