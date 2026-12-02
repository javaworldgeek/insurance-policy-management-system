## **Assignment 5 – REST API Requirements**

**Project:** Insurance Policy Management System\
**Module:** New Business – Policy Application\
**Technology planned:** Java, Spring Boot, REST API

Your five endpoints are a good starting point. For an enterprise insurance system, we should document more than the HTTP method and URL: each API should define its purpose, request data, response, authorization, and business validations.

One design clarification: during New Business, we are managing a **policy application** until underwriting approval and policy issuance. To make the API naming clear, I recommend using `/applications` for application workflow and `/policies` for issued policies. However, to preserve your Day 02 assignment, the first version below follows your `/policies` endpoint naming.

## **1. API Contract – Initial Version**

| Method | Endpoint                        | Purpose                             | Actor               |
| ------ | ------------------------------- | ----------------------------------- | ------------------- |
| POST   | `/api/v1/policies`              | Create a new policy application     | Agent               |
| GET    | `/api/v1/policies/{id}`         | Retrieve policy application details | Agent / Underwriter |
| GET    | `/api/v1/policies`              | List policy applications            | Agent / Underwriter |
| POST   | `/api/v1/policies/{id}/submit`  | Submit application for underwriting | Agent               |
| POST   | `/api/v1/policies/{id}/approve` | Approve application                 | Underwriter         |

## **2. Detailed API Requirements**

### **API-001: Create Policy Application**



POST

`/api/v1/policies`



**Purpose:** Create a new policy application in `DRAFT` status.

Request body:

```
{
  "customerId": 1001,
  "productCode": "MOTOR_COMPREHENSIVE",
  "coverageAmount": 500000,
  "policyTerm": 1
}
```

Successful response — `201 Created`:

```
{
  "id": 101,
  "applicationNumber": "APP-2026-000101",
  "status": "DRAFT",
  "coverageAmount": 500000
}
```

Business rules:

- Customer must exist.
- Product code must be valid.
- Coverage amount must be greater than zero.
- Application number must be unique.
- Initial status must be `DRAFT`.

### **API-002: Retrieve Policy Application**



GET

`/api/v1/policies/{id}`



**Purpose:** Retrieve application details using the application ID.

Example:

```
GET /api/v1/policies/101
```

Successful response — `200 OK`:

```
{
  "id": 101,
  "applicationNumber": "APP-2026-000101",
  "customerId": 1001,
  "productCode": "MOTOR_COMPREHENSIVE",
  "coverageAmount": 500000,
  "premium": 12500,
  "status": "DRAFT"
}
```

Business rules:

- Application must exist.
- User must have permission to view the application.
- Sensitive customer information must be protected.

### **API-003: List Policy Applications**



GET

`/api/v1/policies`



**Purpose:** Retrieve a list of policy applications.

Example:

```
GET /api/v1/policies?page=0&size=10&status=SUBMITTED
```

Successful response — `200 OK`:

```
{
  "content": [
    {
      "id": 101,
      "applicationNumber": "APP-2026-000101",
      "status": "SUBMITTED",
      "premium": 12500
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1
}
```

Business rules:

- Support pagination.
- Support filtering by application status.
- Return only applications accessible to the authenticated user.
- Do not return unlimited records in a single request.

### **API-004: Submit Policy Application**



POST

`/api/v1/policies/{id}/submit`



**Purpose:** Submit a completed application for underwriting review.

Example:

```
POST /api/v1/policies/101/submit
```

Successful response — `200 OK`:

```
{
  "id": 101,
  "status": "SUBMITTED",
  "message": "Application submitted successfully"
}
```

Business rules:

- Application must be in `DRAFT` status.
- Mandatory information must be available.
- Premium must be calculated if required by the product.
- Agent must be authorized to submit the application.
- Submission timestamp must be recorded.

### **API-005: Approve Policy Application**



POST

`/api/v1/policies/{id}/approve`



**Purpose:** Approve a submitted application after underwriting review.

Request body:

```
{
  "decisionReason": "Risk assessment completed successfully"
}
```

Successful response — `200 OK`:

```
{
  "id": 101,
  "status": "APPROVED",
  "approvedBy": "UW-102",
  "message": "Application approved successfully"
}
```

Business rules:

- Only an authorized underwriter can approve.
- Application must be in `UNDER_REVIEW` status.
- Underwriting validations must be completed.
- Approval details must be recorded in audit history.

## **3. Additional APIs to Include**

Your initial five APIs cover the basic workflow, but two important operations are missing.

| Method | Endpoint                                  | Purpose            |
| ------ | ----------------------------------------- | ------------------ |
| POST   | `/api/v1/policies/{id}/calculate-premium` | Calculate premium  |
| POST   | `/api/v1/policies/{id}/reject`            | Reject application |

For rejection, require a reason:

```
{
  "rejectionReason": "Risk does not meet underwriting guidelines"
}
```

Also consider a future endpoint:

`POST /api/v1/policies/{id}/request-information`

This allows an underwriter to return an application to the agent for clarification.

## **4. Standard API Error Contract**

All APIs should return consistent error responses.

Example — application not found:

```
{
  "errorCode": "POLICY_NOT_FOUND",
  "message": "Policy application not found",
  "timestamp": "2026-12-02T10:30:00"
}
```

Recommended HTTP status codes:

| Code                        | Meaning                        |
| --------------------------- | ------------------------------ |
| `200 OK`                    | Request completed successfully |
| `201 Created`               | Application created            |
| `400 Bad Request`           | Invalid request data           |
| `401 Unauthorized`          | User is not authenticated      |
| `403 Forbidden`             | User lacks permission          |
| `404 Not Found`             | Application does not exist     |
| `409 Conflict`              | Invalid status transition      |
| `422 Unprocessable Entity`  | Business validation failed     |
| `500 Internal Server Error` | Unexpected server failure      |