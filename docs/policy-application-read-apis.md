# Policy Application Read APIs

## Purpose
Expose read operations for policy applications, including customer- and status-based filters.

## Base URL
`/api/v1/applications`

## Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/applications` | Retrieve all applications |
| GET | `/api/v1/applications/{id}` | Retrieve an application by UUID |
| GET | `/api/v1/applications/customer/{customerId}` | Retrieve applications for a customer |
| GET | `/api/v1/applications/status/{status}` | Retrieve applications by status |

## Implementation
- Controller: `policy/controller/PolicyApplicationController.java`
- Service: `policy/service/PolicyApplicationService.java`
- Repository: `policy/repository/PolicyApplicationRepository.java`
- Response DTO: `policy/dto/PolicyApplicationResponse.java`
- Exception: `policy/exception/PolicyApplicationNotFoundException.java`

Repository query methods:
- `findByCustomer_Id(UUID customerId)`
- `findByStatusIgnoreCase(String status)`

The service is read-only transactional and maps each application to a response DTO containing application details, customer identity/name, product identity/name, status and dates.

## Error handling
An unknown application UUID raises `PolicyApplicationNotFoundException` and is handled as HTTP 404. A customer/status filter with no matching rows returns an empty list.

## Verification
The following cases were exercised successfully:
- Retrieve all applications.
- Retrieve an application by UUID.
- Retrieve applications for Aarav Sharma using the customer UUID.
- Retrieve applications with status `SUBMITTED`.
- Retrieve a well-formed but unknown application UUID and receive HTTP 404.
