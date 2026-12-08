
# Database Design Decisions
## Insurance Policy Management System

## 1. Why should application number be unique?

The application number is a business identifier used to identify and track a policy application throughout its lifecycle.

Every application must have a unique application number so that the system can distinguish one application from another.

### Business Reasons
- Prevents duplicate application numbers.
- Helps customer service and underwriting teams identify applications.
- Makes it easier to search and track applications.
- Supports audit and reporting requirements.
- Avoids ambiguity when multiple applications belong to the same customer.

### Database Implementation

```sql
application_number VARCHAR(40) NOT NULL UNIQUE
```

The `UNIQUE` constraint ensures that no two applications can have the same application number.

---

## 2. Why should policy number be unique?

The policy number is the unique business identifier of an issued insurance contract.

It is used by customers, agents, policy administrators, and insurance systems to identify a specific policy.

### Business Reasons
- Prevents duplicate policy identifiers.
- Supports policy servicing and renewals.
- Helps identify policies during claims processing.
- Enables accurate reporting and auditing.
- Avoids confusion when a customer has multiple policies.

### Database Implementation

```sql
policy_number VARCHAR(40) NOT NULL UNIQUE
```

The `UNIQUE` constraint ensures that every issued policy has a distinct policy number.

---

## 3. Why should premium be stored as DECIMAL rather than FLOAT?

Premium is a financial value. Financial calculations require accurate decimal precision.

`FLOAT` stores approximate numeric values and may introduce rounding errors.

For example, a floating-point calculation may produce a value such as:

```text
1000.0000000001
```

This is undesirable when calculating insurance premiums, taxes, discounts, or payment amounts.

### Business Reasons
- Maintains accurate financial values.
- Avoids floating-point rounding issues.
- Supports reliable premium calculations.
- Ensures consistent financial reporting.

### Database Implementation

```sql
premium NUMERIC(12, 2) NOT NULL
```

PostgreSQL `NUMERIC` provides exact decimal storage.

`DECIMAL` and `NUMERIC` are equivalent in PostgreSQL.

---

## 4. Why do we need foreign keys?

Foreign keys establish relationships between database tables and enforce referential integrity.

They ensure that a record cannot reference a non-existent record in another table.

### Business Reasons
- Prevents applications from referencing invalid customers.
- Prevents policies from referencing invalid products.
- Maintains consistency between related entities.
- Avoids orphan records.
- Enforces the relationships defined in the ER diagram.

### Example

```sql
FOREIGN KEY (customer_id)
REFERENCES customers(id)
```

This ensures that every policy application references an existing customer.

Without foreign keys, invalid or inconsistent data could enter the database.

---

## 5. Why should we maintain application status history?

Application status history maintains an audit trail of status changes throughout the policy application lifecycle.

The current application status alone does not explain how the application reached that state.

### Business Reasons
- Tracks the complete application journey.
- Helps underwriting teams understand previous decisions.
- Supports audit and compliance requirements.
- Helps investigate customer complaints.
- Records when an application was approved or rejected.
- Provides visibility into processing delays.

### Example

```text
Submitted
    |
    v
Under Review
    |
    v
Approved
    |
    v
Policy Issued
```

Each transition can be stored as a separate record in the `application_status_history` table.

This allows the system to retain historical information even when the current status changes.

---

## 6. Should a rejected application create a policy record?

No. A rejected application should not create an issued policy record.

A policy application represents a request for insurance coverage, whereas a policy represents an issued insurance contract.

### Business Reasons
- A rejected application does not provide insurance coverage.
- Prevents incorrect policy records.
- Avoids confusion during policy servicing.
- Maintains accurate policy counts and reports.
- Ensures that only approved applications proceed to issuance.

### Expected Behaviour

| Application Status | Policy Record |
|---|---|
| Draft | Not created |
| Submitted | Not created |
| Under Review | Not created |
| Approved | Created after issuance conditions are satisfied |
| Rejected | Not created |
| Withdrawn | Not created |
| Issued | Exists |

An approved application does not necessarily mean the policy has already been issued. Policy creation should occur only when the issuance process is completed.

---

## 7. Should customer email be unique? What are the business implications?

For the initial version of this system, customer email is defined as unique.

### Business Reasons
- Helps identify customers during registration.
- Prevents duplicate customer records.
- Supports email-based communication.
- Simplifies customer lookup.
- Helps reduce accidental duplicate registrations.

### Database Implementation

```sql
email VARCHAR(254) NOT NULL UNIQUE
```

### Business Considerations

In a real insurance system, email uniqueness depends on the business requirements.

For example:
- A family may share one email address.
- An organization may use a common email address.
- A customer may change their email address.
- Some customers may not have an email address.

Therefore, email uniqueness should be treated as a business decision rather than a universal rule.

For a production system, customer identity should not depend only on email. A separate customer identifier and appropriate identity verification process should be maintained.

---

## 8. Why do we need created_at and updated_at columns?

The `created_at` and `updated_at` columns provide audit information about database records.

### created_at

Records when the database record was initially created.

### updated_at

Records when the database record was last modified.

### Business Reasons
- Helps track when records were created.
- Supports operational monitoring.
- Helps investigate data changes.
- Supports audit and reporting requirements.
- Helps identify recently modified records.
- Provides useful information during debugging.

### Database Implementation

```sql
created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
```

The `created_at` value is automatically populated when a record is inserted.

The `updated_at` value must be refreshed whenever the record is modified. This can be handled through application logic or a database trigger.

---

## Conclusion

These database design decisions help maintain data integrity, consistency, traceability, and reliability in the Insurance Policy Management System.

The schema uses:
- Unique business identifiers.
- UUID primary keys.
- Foreign keys for referential integrity.
- Exact decimal types for financial values.
- Status history for auditability.
- Timestamp fields for tracking record changes.

These principles provide a solid foundation for implementing the database using Spring Boot, JPA, and PostgreSQL.