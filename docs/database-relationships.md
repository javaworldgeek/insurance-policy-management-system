
# Database Relationships
## Insurance Policy Management System

## 1. Overview

The Insurance Policy Management System contains the following entities:

1. Customer
2. Insurance Product
3. Policy Application
4. Policy
5. Application Status History

These entities are connected through relationships that represent the insurance application and policy issuance lifecycle.

---

## 2. Customer and Policy Application

**Relationship:** One-to-Many

### Business Rule
One customer can submit multiple policy applications. Each policy application must belong to exactly one customer.

### Explanation
A customer may apply for different insurance products or submit multiple applications over time.

For example, a customer may submit:
- One Motor Insurance application
- One Home Insurance application
- Another Motor Insurance application for a different vehicle

Each application is associated with the same customer.

### Cardinality

Customer (1) → Policy Application (0..*)

### Foreign Key
`policy_applications.customer_id` references `customers.id`.

---

## 3. Insurance Product and Policy Application

**Relationship:** One-to-Many

### Business Rule
One insurance product can have multiple policy applications. Each policy application must be associated with exactly one insurance product.

### Explanation
Multiple customers can apply for the same insurance product.

For example, hundreds of customers may submit applications for Motor Insurance.

The system maintains the product information centrally and links each application to the selected product.

### Cardinality

Insurance Product (1) → Policy Application (0..*)

### Foreign Key
`policy_applications.product_id` references `insurance_products.id`.

---

## 4. Customer and Policy

**Relationship:** One-to-Many

### Business Rule
One customer can hold multiple insurance policies. Each policy must belong to exactly one customer.

### Explanation
A customer may have multiple active or historical policies.

For example:
- Motor Insurance Policy
- Home Insurance Policy
- Commercial Insurance Policy

The policy record identifies the customer who owns the insurance coverage.

### Cardinality

Customer (1) → Policy (0..*)

### Foreign Key
`policies.customer_id` references `customers.id`.

---

## 5. Insurance Product and Policy

**Relationship:** One-to-Many

### Business Rule
One insurance product can have multiple issued policies. Each policy must be associated with exactly one insurance product.

### Explanation
An insurance product defines the type of coverage offered by the organization.

Multiple customers can purchase the same insurance product, resulting in multiple issued policies.

### Cardinality

Insurance Product (1) → Policy (0..*)

### Foreign Key
`policies.product_id` references `insurance_products.id`.

---

## 6. Policy Application and Policy

**Relationship:** One-to-One (Optional)

### Business Rule
One policy application may result in one issued policy. A policy must originate from one approved application.

### Explanation
A policy application represents a request for insurance coverage.

A policy represents the actual insurance contract issued after the application completes the required approval and issuance process.

Not every application results in a policy.

For example:
- An approved application may result in a policy.
- A rejected application does not result in a policy.
- A withdrawn application does not result in a policy.
- A pending application does not result in a policy yet.

### Cardinality

Policy Application (1) → Policy (0..1)

Policy (1) → Policy Application (1)

### Foreign Key
`policies.application_id` references `policy_applications.id`.

The `application_id` column in the policies table should have a UNIQUE constraint to enforce the one-to-one relationship.

---

## 7. Policy Application and Application Status History

**Relationship:** One-to-Many

### Business Rule
One policy application can have multiple status history records. Each status history record must belong to exactly one policy application.

### Explanation
The application status history maintains an audit trail of status changes.

For example:

Submitted → Under Review → Approved → Policy Issued

Each transition can be recorded as a separate history entry.

### Cardinality

Policy Application (1) → Application Status History (0..*)

### Foreign Key
`application_status_history.application_id` references `policy_applications.id`.

---

## 8. Many-to-Many Relationships

### Current Design
There are no direct many-to-many relationships in the current version of the system.

### Explanation
The current business rules allow:
- One customer to have multiple applications.
- One product to have multiple applications.
- One customer to have multiple policies.
- One product to have multiple policies.

Each application and policy is linked to one customer and one product.

### Future Enhancement
A many-to-many relationship may be required if a single policy can cover multiple insured items or multiple beneficiaries.

In such a scenario, an additional mapping entity or association table may be introduced.

---

## 9. Relationship Summary

| Entity A | Entity B | Relationship | Cardinality |
|---|---|---|---|
| Customer | Policy Application | One-to-Many | 1 : 0..* |
| Insurance Product | Policy Application | One-to-Many | 1 : 0..* |
| Customer | Policy | One-to-Many | 1 : 0..* |
| Insurance Product | Policy | One-to-Many | 1 : 0..* |
| Policy Application | Policy | One-to-One (Optional) | 1 : 0..1 |
| Policy Application | Application Status History | One-to-Many | 1 : 0..* |

---

## 10. Database Design Considerations

1. Every entity must have a primary key.
2. Foreign keys must enforce referential integrity.
3. A policy application must reference a valid customer and insurance product.
4. A policy must reference a valid customer, insurance product, and policy application.
5. The policy application reference in the policies table must be unique.
6. Application status history records must not exist without a valid policy application.
7. Relationships should be implemented using foreign keys rather than storing duplicate descriptive information.

---

## Conclusion

The database relationships represent the core insurance business flow:

Customer → Policy Application → Underwriting and Approval → Policy Issuance

Insurance Product defines the coverage selected by the customer, while Application Status History tracks the application's lifecycle.

This relationship model provides a foundation for implementing the database schema, JPA entity mappings, and REST APIs in the upcoming development assignments.