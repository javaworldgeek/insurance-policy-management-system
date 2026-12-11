# Global Exception Handling

## Purpose
Centralize application-level exception-to-HTTP-response mapping.

## Location
`com/company/insurance/exception/GlobalExceptionHandler.java`

The global handler is located under the root application package because it handles exceptions across modules. Business-specific exception classes remain in the policy module.

## Exceptions covered during Day 06
- `CustomerNotFoundException`
- `InsuranceProductNotFoundException`
- `PolicyApplicationNotFoundException`

## Expected behavior
For a missing resource, the handler returns HTTP 404 and a structured response containing:
- `timestamp`
- `message`
- `error` (for example, `NOT_FOUND`)
- `status` (404)

## Verification
The customer, product and policy application not-found cases were exercised. The Customer 360 endpoint was also tested with a non-existent customer UUID and returned HTTP 404.
