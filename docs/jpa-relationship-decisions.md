# JPA Relationship Design Decisions

## 1. Purpose

This document explains the relationship mappings implemented between the JPA entities in the Insurance Policy Management System.

The mappings are based on the PostgreSQL database schema designed in Day 03.

The objective is to maintain consistency between the database relationships and the Java entity model.

## 2. Entities Involved

The following entities participate in the relationship mappings:

- Customer
- InsuranceProduct
- PolicyApplication
- Policy
- ApplicationStatusHistory

## 3. Relationship Decisions

### 3.1 Customer → PolicyApplication

**Relationship:** One-to-Many

**Decision:**

One customer can submit multiple policy applications. Each policy application belongs to one customer.

**JPA Mapping:**

In `Customer`:

```java
@OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
private List<PolicyApplication> applications;
```

In `PolicyApplication`:

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "customer_id", nullable = false)
private Customer customer;
```

**Reason:**

A customer may apply for multiple insurance products or submit multiple applications over time.

The foreign key `customer_id` is stored in the `policy_applications` table.

The `PolicyApplication` entity is the owning side because it contains the foreign-key mapping.

### 3.2 InsuranceProduct → PolicyApplication

**Relationship:** One-to-Many

**Decision:**

One insurance product can have multiple policy applications. Each application refers to one insurance product.

**JPA Mapping:**

In `InsuranceProduct`:

```java
@OneToMany(mappedBy = "insuranceProduct", fetch = FetchType.LAZY)
private List<PolicyApplication> applications;
```

In `PolicyApplication`:

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "product_id", nullable = false)
private InsuranceProduct insuranceProduct;
```

**Reason:**

An insurance product can be selected by multiple customers when submitting applications.

The foreign key `product_id` is stored in the `policy_applications` table.

### 3.3 PolicyApplication → ApplicationStatusHistory

**Relationship:** One-to-Many

**Decision:**

One policy application can have multiple status-history records. Each history record belongs to one application.

**JPA Mapping:**

In `PolicyApplication`:

```java
@OneToMany(
    mappedBy = "application",
    cascade = CascadeType.ALL,
    fetch = FetchType.LAZY
)
private List<ApplicationStatusHistory> statusHistory;
```

In `ApplicationStatusHistory`:

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "application_id", nullable = false)
private PolicyApplication application;
```

**Reason:**

Policy applications progress through different lifecycle states, such as submitted, under review, approved, or rejected.

Maintaining status history provides traceability of application status changes.

The foreign key `application_id` is stored in the `application_status_history` table.

### 3.4 Policy → PolicyApplication

**Relationship:** One-to-One

**Decision:**

A policy is issued from an approved policy application.

The relationship is mapped as One-to-One because the `application_id` column in the `policies` table is unique in the database schema.

**JPA Mapping:**

In `Policy`:

```java
@OneToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "application_id", unique = true)
private PolicyApplication application;
```

Optional inverse mapping in `PolicyApplication`:

```java
@OneToOne(mappedBy = "application", fetch = FetchType.LAZY)
private Policy policy;
```

**Reason:**

The unique constraint on `application_id` prevents multiple policies from being associated with the same application.

This supports the business rule that an approved application results in one issued policy.

If the database schema changes and permits multiple policies per application, the relationship must be reconsidered.

## 4. Owning Side and Inverse Side

In JPA, the owning side is responsible for managing the foreign-key relationship.

The owning side generally contains the `@JoinColumn` annotation.

| Relationship | Owning Entity | Foreign-Key Column |
|---|---|---|
| Customer – PolicyApplication | PolicyApplication | customer_id |
| InsuranceProduct – PolicyApplication | PolicyApplication | product_id |
| PolicyApplication – ApplicationStatusHistory | ApplicationStatusHistory | application_id |
| Policy – PolicyApplication | Policy | application_id |

The inverse side uses the `mappedBy` attribute to refer to the owning entity's Java field.

This avoids creating duplicate foreign-key mappings.

## 5. Fetch Strategy Decisions

The relationships use `FetchType.LAZY` where appropriate.

**Reason:**

- Avoid loading related entities unnecessarily.
- Reduce unnecessary database queries and data transfer.
- Improve performance when retrieving individual records.
- Allow the application to control when related data is accessed.

Related entities should be fetched explicitly when required by a service or API operation.

## 6. Cascade Decisions

Cascade operations are used selectively.

For the application-status-history relationship, `CascadeType.ALL` may be used because the history records are associated with the lifecycle of the application.

Cascade operations should not be applied indiscriminately to customer, product, or policy relationships.

Customer and insurance-product records are independent business entities and should not be deleted automatically when an application is deleted.

Status-history records are audit information and should generally be retained according to the application's audit and data-retention requirements.

## 7. Database Constraints

The PostgreSQL schema remains the source of truth for relationship integrity.

The following constraints must be maintained:

- Foreign-key constraints for entity relationships.
- Unique application numbers.
- Unique policy numbers.
- Unique `application_id` in the policies table for the One-to-One relationship.
- Not-null constraints for mandatory relationships.

JPA annotations describe the entity mappings but do not replace database constraints.

## 8. Conclusion

The JPA relationship mappings represent the business relationships defined in the Insurance Policy Management System.

The mappings maintain consistency between Java entities and PostgreSQL foreign keys.

These decisions provide a foundation for implementing repositories, services, and REST APIs while preserving referential integrity and supporting the policy lifecycle.