# Insurance Product Read APIs

## Purpose
Expose read operations for insurance products, including filtering to active products.

## Base URL
`/api/v1/products`

## Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/products` | Retrieve all products |
| GET | `/api/v1/products/{id}` | Retrieve a product by UUID |
| GET | `/api/v1/products/active` | Retrieve active products |

## Implementation
- Controller: `policy/controller/InsuranceProductController.java`
- Service: `policy/service/InsuranceProductService.java`
- Repository: `policy/repository/InsuranceProductRepository.java`
- Response DTO: `policy/dto/InsuranceProductResponse.java`
- Exception: `policy/exception/InsuranceProductNotFoundException.java`

The repository includes `findByActiveTrue()` for active-product filtering. The service maps `InsuranceProduct` entities to `InsuranceProductResponse` DTOs.

## Error handling
An unknown product UUID raises `InsuranceProductNotFoundException`. The `GlobalExceptionHandler` maps it to HTTP 404 with the `NOT_FOUND` error code.

## Verification
The tested product records included:
- `MOTOR-COMP` — Comprehensive Motor Insurance
- `HEALTH-FAM` — Family Health Insurance
- `HOME-PROT` — Home Protection Insurance

The all-products, individual-product and active-products endpoints were exercised successfully. The invalid-product-ID case returned HTTP 404.
