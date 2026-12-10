# DTO Design Decisions – Insurance Policy Management System

## 1. Introduction

DTO stands for Data Transfer Object.

DTOs are Java objects used to transfer data between different layers of an application, particularly between the client and backend services.

In our Insurance Policy Management System, we use two customer DTOs:

- `CustomerRequest`
- `CustomerResponse`

These classes separate the external API contract from the internal database entity.

## 2. Why Do We Use DTOs?

We use DTOs for the following reasons.

### 2.1 Data Security

JPA entities may contain internal database fields that should not be exposed to external clients.

DTOs allow us to control exactly which fields are exposed through REST APIs.

For example, our Customer entity may evolve to contain internal audit information or additional sensitive fields. We can prevent accidental exposure by controlling the response DTO.

### 2.2 Separation of Concerns

JPA entities represent database records, whereas DTOs represent data exchanged through APIs.

Keeping them separate ensures that changes to database structures do not automatically affect our external API contracts.

### 2.3 Flexibility

We can modify our database entity without necessarily changing the API request and response structures.

Similarly, we can introduce new API fields without directly changing the database entity.

### 2.4 Validation

Request DTOs allow us to define input validation rules.

For example:

- Customer name should not be blank.
- Email should have a valid format.
- Phone number should follow the expected length.

We will implement these validation rules using Jakarta Bean Validation annotations.

### 2.5 Controlled API Responses

We can decide which information should be returned to clients.

For example, when registering a customer:

The client sends:
- First name
- Last name
- Email
- Phone

The server returns:
- Customer ID
- First name
- Last name
- Email
- Phone
- Created timestamp
- Updated timestamp

The client does not control database-generated identifiers or audit timestamps.

## 3. Why Should We Avoid Returning JPA Entities Directly?

Returning JPA entities directly from REST APIs can create several problems.

1. **Security risks:** Internal database fields may accidentally become visible to external clients.
2. **Tight coupling:** API contracts become dependent on database entity structures.
3. **Serialization problems:** Hibernate lazy-loading relationships can cause serialization errors or unexpected database queries.
4. **Uncontrolled data exposure:** Changes to entity fields may unintentionally change API responses.
5. **Maintenance challenges:** Database changes can force unnecessary API changes.
6. **Performance concerns:** Entity relationships may trigger unnecessary data retrieval.

Therefore, we use DTOs to maintain a clear separation between the API layer and persistence layer.

## 4. Customer DTO Design

### CustomerRequest

Represents customer registration information received from the client.

Fields:
- firstName
- lastName
- email
- phone

It does not contain:
- id
- createdAt
- updatedAt

These fields are generated or managed by the backend.

### CustomerResponse

Represents customer information returned to the client.

Fields:
- id
- firstName
- lastName
- email
- phone
- createdAt
- updatedAt

## 5. Entity vs DTO Comparison

| Aspect | JPA Entity | DTO |
|---|---|---|
| Purpose | Database mapping | Data transfer |
| JPA annotations | Yes | No |
| Database mapping | Yes | No |
| API communication | Not directly | Yes |
| Validation | Persistence constraints | Request validation |
| Primary key | Yes | Depends on use case |
| Audit fields | Yes | Depends on response requirements |

## 6. Conclusion

DTOs provide a clear separation between the database model and external API contracts.

In our Insurance Policy Management System:

- `Customer` represents the database entity.
- `CustomerRequest` represents incoming customer data.
- `CustomerResponse` represents outgoing customer data.

This design improves security, flexibility, maintainability, and testability.

We will follow the same DTO-based approach for other business modules, including Insurance Products, Policy Applications, and Policies.