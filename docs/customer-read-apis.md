# Customer Read APIs

## Purpose
Expose read operations for customer information through the Customer module.

## Base URL
`/api/v1/customers`

## Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/customers` | Retrieve all customers |
| GET | `/api/v1/customers/{id}` | Retrieve a customer by UUID |

## Implementation
- Controller: `policy/controller/CustomerController.java`
- Service: `policy/service/CustomerService.java`
- Repository: `policy/repository/CustomerRepository.java`
- Response DTO: `policy/dto/CustomerResponse.java`

The controller delegates to `CustomerService`. The service retrieves entities through `CustomerRepository` and maps them to `CustomerResponse`, rather than returning JPA entities directly.

## Error handling
A customer ID that does not exist raises `CustomerNotFoundException`. The application-level `GlobalExceptionHandler` returns a `404 NOT_FOUND` response.

## Verification
The project testing session verified:
- `GET /api/v1/customers` returned the seeded customer records.
- `GET /api/v1/customers/{id}` returned an individual customer.
- A well-formed but unknown UUID returned HTTP 404.
