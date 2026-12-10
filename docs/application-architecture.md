# Application Architecture – Insurance Policy Management System

## 1. Introduction

The Insurance Policy Management System follows a layered architecture using Spring Boot. Each layer has a clearly defined responsibility, making the application easier to maintain, test, extend, and scale.

The application uses the following technologies:

- **Spring Boot:** Application framework.
- **Spring Web:** Building REST APIs.
- **Spring Data JPA:** Database interaction.
- **Hibernate:** ORM (Object Relational Mapping) implementation.
- **PostgreSQL:** Relational database.
- **Java:** Backend programming language.

## 2. Application Architecture

The application follows a layered architecture consisting of the following components:

```text
                  Client
             (Postman / REST Client)
                      |
                      | HTTP Request
                      v
             CustomerController
                      |
                      | Method Invocation
                      v
               CustomerService
                      |
                      | Repository Method Call
                      v
             CustomerRepository
                      |
                      | JPA / Hibernate
                      v
                 PostgreSQL
                (customers table)
```

### 2.1 Client Layer

**Responsibility:**

The client layer is responsible for communicating with the backend application through HTTP requests.

Examples:
- Postman
- Web applications
- Mobile applications
- Other backend services

The client sends requests to REST endpoints and receives HTTP responses.

Example:

```http
POST /api/v1/customers
Content-Type: application/json
```

Request body:

```json
{
  "firstName": "Arun",
  "lastName": "Kumar",
  "email": "arun.kumar@example.com"
}
```

### 2.2 Controller Layer

**Responsibility:**

The controller layer acts as the entry point for incoming HTTP requests.

In our application, `CustomerController` handles customer-related REST API requests.

Responsibilities include:

- Exposing REST endpoints.
- Accepting HTTP requests.
- Reading request parameters and request bodies.
- Performing basic request validation.
- Invoking the appropriate service methods.
- Returning HTTP responses with appropriate status codes.

Example:

```java
@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        CustomerResponse response =
                customerService.createCustomer(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}
```

The controller should remain thin and should not contain business logic or database operations.

### 2.3 Service Layer

**Responsibility:**

The service layer contains the business logic of the application.

In our application, `CustomerService` handles customer-related business operations.

Responsibilities include:

- Implementing business rules.
- Validating business conditions.
- Coordinating operations across multiple repositories when required.
- Converting request DTOs into entities.
- Invoking repository methods.
- Converting entities into response DTOs.
- Managing transaction boundaries.

Example business rules:

- A customer must have valid information.
- A customer must exist before performing customer-specific operations.
- Duplicate customer registrations should be handled according to business requirements.

Example:

```java
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {

        Customer customer = new Customer();

        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setEmail(request.getEmail());

        Customer savedCustomer = customerRepository.save(customer);

        CustomerResponse response = new CustomerResponse();

        response.setCustomerId(savedCustomer.getCustomerId());
        response.setFirstName(savedCustomer.getFirstName());
        response.setLastName(savedCustomer.getLastName());
        response.setEmail(savedCustomer.getEmail());

        return response;
    }
}
```

The service layer acts as the bridge between the controller and repository layers.

### 2.4 Repository Layer

**Responsibility:**

The repository layer is responsible for communicating with the database.

In our application, `CustomerRepository` handles customer-related database operations.

We use Spring Data JPA to avoid writing repetitive database access code.

Example:

```java
@Repository
public interface CustomerRepository
        extends JpaRepository<Customer, Long> {
}
```

By extending `JpaRepository`, we automatically get methods such as:

- `save()`
- `findById()`
- `findAll()`
- `deleteById()`
- `existsById()`

We can also define custom query methods when required.

Example:

```java
Optional<Customer> findByEmail(String email);
```

The repository abstracts database access from the service layer.

### 2.5 Database Layer

**Responsibility:**

PostgreSQL is responsible for permanently storing and retrieving application data.

In our project, customer information is stored in the `customers` table.

Hibernate acts as the ORM framework and maps Java entities to database tables.

For example:

| Java Entity | PostgreSQL |
|---|---|
| Customer | customers |
| customerId | customer_id |
| firstName | first_name |
| lastName | last_name |
| email | email |

The database ensures data persistence and supports constraints such as primary keys, foreign keys, unique constraints, and not-null constraints.

---

## 3. Why Should a Controller Not Contain Business Logic?

A controller should focus only on handling HTTP requests and responses.

Including business logic in controllers creates several problems:

1. **Tight coupling:** HTTP handling and business logic become dependent on each other.
2. **Code duplication:** The same business logic may need to be repeated across multiple controllers.
3. **Difficult testing:** Testing business rules requires dealing with controller-specific concerns.
4. **Poor maintainability:** Controllers become large and difficult to understand.
5. **Limited reusability:** Other components cannot easily reuse business logic.

### Our Approach

The controller delegates business operations to the service layer.

For example:

When creating a customer, the controller receives the request and calls `customerService.createCustomer()`.

The service handles the business operation and returns the result.

This separation makes the application easier to maintain and test.

---

## 4. Why Should a Service Not Directly Execute SQL?

The service layer should focus on business operations rather than database implementation details.

If services directly execute SQL queries, the following problems can occur:

1. **Tight coupling:** Business logic becomes dependent on database-specific SQL.
2. **Code duplication:** Similar SQL operations may be repeated across services.
3. **Difficult maintenance:** Database changes can require modifications throughout the service layer.
4. **Poor testability:** Database operations become harder to isolate during unit testing.
5. **Reduced abstraction:** Business logic becomes mixed with persistence logic.

### Our Approach

We use Spring Data JPA repositories to abstract database operations.

For example:

```java
customerRepository.save(customer);
```

Instead of writing:

```sql
INSERT INTO customers (...)
VALUES (...);
```

Hibernate generates the necessary SQL statements based on the entity mappings and repository operations.

This allows developers to focus on business requirements rather than repetitive SQL execution.

**Important:** Complex queries are still supported through repositories using JPQL, native SQL, or custom repository implementations when necessary.

---

## 5. What Is the Responsibility of a Repository?

The repository is responsible for abstracting data access operations.

Its primary responsibilities are:

- Saving records.
- Retrieving records.
- Updating records.
- Deleting records.
- Checking whether records exist.
- Executing custom database queries.

In our application, `CustomerRepository` provides access to customer data.

The service layer calls repository methods without needing to know how the underlying database operations are implemented.

This separation follows the Repository Pattern and improves maintainability and testability.

---

## 6. Why Do We Use DTOs?

DTO stands for Data Transfer Object.

DTOs are used to transfer data between different layers of an application, particularly between the client and the backend.

We use two DTOs in our customer API:

1. `CustomerRequest`
2. `CustomerResponse`

### CustomerRequest

Represents the information received from the client.

Example:

```json
{
  "firstName": "Arun",
  "lastName": "Kumar",
  "email": "arun.kumar@example.com"
}
```

### CustomerResponse

Represents the information returned to the client.

Example:

```json
{
  "customerId": 101,
  "firstName": "Arun",
  "lastName": "Kumar",
  "email": "arun.kumar@example.com"
}
```

### Benefits of DTOs

1. **Data security:** Internal entity fields are not automatically exposed to external clients.
2. **Separation of concerns:** API contracts remain independent of database entity structures.
3. **Flexibility:** We can change database entities without necessarily changing API contracts.
4. **Validation:** Request DTOs can contain validation annotations.
5. **Controlled responses:** We can decide exactly which fields should be returned.
6. **Maintainability:** API request and response structures can evolve independently.

### Why Not Return JPA Entities Directly?

Returning entities directly can expose internal database fields, create unwanted serialization behavior, and tightly couple REST APIs to database structures.

For these reasons, we use DTOs to maintain a clear separation between the API layer and persistence layer.

---

## 7. What Happens When a Client Sends a POST Request?

Consider the following request:

```http
POST /api/v1/customers
Content-Type: application/json
```

Request body:

```json
{
  "firstName": "Arun",
  "lastName": "Kumar",
  "email": "arun.kumar@example.com"
}
```

The request travels through the following steps.

### Step 1: Client Sends the Request

Postman sends an HTTP POST request to:

`/api/v1/customers`

### Step 2: Spring Boot Receives the Request

Spring MVC identifies the matching controller using the request mapping.

`CustomerController` receives the request.

### Step 3: Request Body Is Converted into a DTO

Spring uses Jackson to deserialize the incoming JSON into a `CustomerRequest` Java object.

### Step 4: Request Validation

The `@Valid` annotation triggers validation based on the constraints defined in `CustomerRequest`.

If validation fails, Spring returns an HTTP 400 response and the service is not invoked.

### Step 5: Controller Invokes the Service

If validation succeeds, the controller calls:

```java
customerService.createCustomer(request);
```

### Step 6: Service Applies Business Logic

The service:

- Processes the customer request.
- Performs applicable business validations.
- Converts the DTO into a Customer entity.
- Calls the repository to persist the entity.

### Step 7: Repository Interacts with PostgreSQL

The repository's `save()` method delegates persistence to Spring Data JPA.

Hibernate generates the appropriate SQL INSERT statement and executes it against PostgreSQL.

### Step 8: Database Saves the Customer

PostgreSQL stores the customer information and generates the primary key if configured to do so.

### Step 9: Service Converts Entity into Response DTO

The saved entity is converted into a `CustomerResponse` object.

### Step 10: Controller Returns the HTTP Response

The controller returns:

- HTTP status: `201 Created`
- Response body: CustomerResponse JSON

The client receives the newly created customer information.

---

## 8. Architectural Design Principles Followed

Our application follows these principles:

| Principle | Implementation |
|---|---|
| Separation of Concerns | Each layer has a defined responsibility |
| Single Responsibility Principle | Classes focus on specific responsibilities |
| Loose Coupling | Layers communicate through interfaces and defined contracts |
| High Cohesion | Related functionality is grouped together |
| Repository Pattern | Database access is abstracted |
| DTO Pattern | API data transfer is separated from entities |
| Dependency Injection | Spring manages object dependencies |
| Transaction Management | Service layer manages transactional operations |

---

## 9. Conclusion

The Insurance Policy Management System follows a layered architecture using Spring Boot, Spring Data JPA, Hibernate, and PostgreSQL.

Each layer has a specific responsibility:

- **Client:** Sends HTTP requests and receives responses.
- **Controller:** Handles incoming HTTP requests and outgoing responses.
- **Service:** Implements business logic and coordinates operations.
- **Repository:** Handles database access.
- **PostgreSQL:** Stores application data permanently.

This architecture provides a maintainable, testable, reusable, and extensible foundation for developing enterprise-level insurance applications.

As the project grows, the same architectural approach will be extended to other business modules, including Insurance Products, Policy Applications, Policy Issuance, Renewals, Endorsements, and Cancellations.