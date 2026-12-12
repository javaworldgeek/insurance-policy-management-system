# Policy Read Service

## Purpose
Retrieve issued policy information for a customer. This service is also used by the Customer 360 aggregation.

## Data model
The `Policy` entity maps to the `policies` table and includes:
- Policy UUID and policy number
- Customer relationship
- Insurance product relationship
- Optional originating policy application relationship
- Start and end dates
- Premium (`BigDecimal`)
- Status
- Created and updated timestamps

## Repository
`policy/repository/PolicyRepository.java`

Customer lookup method:
```java
List<Policy> findByCustomer_Id(UUID customerId);
```

## Response DTO
`policy/dto/PolicyResponse.java`

The DTO exposes policy identity, customer and product IDs, product name, coverage dates, premium, status and audit timestamps. The API returns DTOs rather than JPA entities.

## Service
`policy/service/PolicyService.java`

`getPoliciesByCustomer(UUID customerId)` retrieves policies through the repository and maps them to `PolicyResponse`. The service uses read-only transaction semantics while accessing lazy relationships.

## Verification
The policy service was compiled successfully and its returned policy data was verified through the Customer 360 endpoint. The observed example included policy number `POL-2026-000001`, product `Comprehensive Motor Insurance`, premium `12500` and status `ACTIVE`.
