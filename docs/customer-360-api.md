# Customer 360 API

## Purpose
Provide a consolidated customer view containing the customer profile, policy applications and issued policies in one API response.

## Endpoint
`GET /api/v1/customers/{id}/360`

Example:
```http
GET http://localhost:8080/api/v1/customers/10000000-0000-0000-0000-000000000001/360
```

## Response structure
The `Customer360Response` DTO contains:
- `customer`: `CustomerResponse`
- `applications`: list of `PolicyApplicationResponse`
- `policies`: list of `PolicyResponse`

Illustrative structure:
```json
{
  "customer": {},
  "applications": [],
  "policies": []
}
```

The actual arrays contain the records associated with the requested customer. An empty list is valid when the customer has no applications or policies.

## Design and implementation
- Controller: `policy/controller/CustomerController.java`
- Aggregation service: `policy/service/Customer360Service.java`
- Response DTO: `policy/dto/Customer360Response.java`

`Customer360Service` coordinates the existing:
1. `CustomerService` to retrieve the customer profile.
2. `PolicyApplicationService` to retrieve applications for the customer.
3. `PolicyService` to retrieve issued policies for the customer.

The controller exposes the endpoint using `@GetMapping("/{id}/360")`. Existing customer create and read endpoints remain in place.

## Error handling
The aggregation service retrieves the customer first. If the customer does not exist, `CustomerNotFoundException` is raised and the global exception handler returns HTTP 404.

## Verification
The successful test for Aarav Sharma returned:
- Customer profile and contact details.
- Application `APP-2026-000001`.
- Product `Comprehensive Motor Insurance`.
- Policy `POL-2026-000001`.
- Premium `12500`.
- Policy status `ACTIVE`.

A request using the well-formed but unknown customer UUID `10000000-0000-0000-0000-000000000099` returned HTTP 404 with error `NOT_FOUND`.
