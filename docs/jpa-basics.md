
# JPA Basics

## 1. What is JPA?

JPA stands for Java Persistence API.

It is a Java specification that defines how Java objects can be stored, retrieved, updated, and deleted from a relational database.

JPA provides a standard way to map Java objects to database tables.

It helps developers work with database records using Java objects instead of writing SQL queries for every operation.

JPA itself is not an implementation. It defines interfaces, annotations, and rules that persistence providers must follow.

## 2. What is Hibernate?

Hibernate is an ORM (Object-Relational Mapping) framework and one of the most widely used implementations of JPA.

Hibernate converts Java objects into database records and database records into Java objects.

It also provides additional features such as:

- Automatic SQL generation
- First-level and second-level caching
- Lazy loading
- Transaction management integration
- Database-specific optimizations

In Spring Boot applications, Hibernate is commonly used as the JPA provider.

## 3. Difference Between JPA and Hibernate

| JPA | Hibernate |
|---|---|
| JPA is a specification. | Hibernate is an implementation. |
| Defines standard interfaces and annotations. | Implements JPA interfaces and behavior. |
| Does not execute database operations by itself. | Executes database operations through JDBC. |
| Allows switching between compatible implementations. | Provides JPA support and additional Hibernate-specific features. |

Example:

Spring Data JPA provides repository abstractions, JPA defines the persistence standard, and Hibernate commonly performs the actual ORM operations.

## 4. What is an Entity?

An entity is a Java class that represents a persistent object in a database.

Each entity instance generally represents one record in a database table.

For example, in our Insurance Policy Management System, a Policy entity represents a policy record.

```java
public class Policy {
    private Long id;
    private String policyNumber;
    private String status;
}
```

When mapped as a JPA entity, this Java class can be persisted into a database table.

## 5. What is the Purpose of @Entity?

The `@Entity` annotation marks a Java class as a JPA entity.

It tells the persistence provider that instances of this class should be managed and persisted.

Example:

```java
import jakarta.persistence.Entity;

@Entity
public class Policy {
}
```

By default, the entity name is based on the Java class name.

An entity must have a primary key defined using `@Id`.

## 6. What is the Purpose of @Table?

The `@Table` annotation specifies the database table associated with an entity.

It is useful when the database table name differs from the Java class name.

Example:

```java
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "policies")
public class Policy {
}
```

Here, the `Policy` Java class maps to the `policies` database table.

The annotation can also define schema names and database constraints.

## 7. What is the Purpose of @Id?

The `@Id` annotation identifies the primary key of an entity.

A primary key uniquely identifies each record in a database table.

Example:

```java
@Id
private Long id;
```

In our insurance application, the `id` field can uniquely identify a policy record.

The policy number is also a business identifier, but it should not be confused with the database primary key.

## 8. What is the Purpose of @GeneratedValue?

The `@GeneratedValue` annotation specifies how the primary key value should be generated.

Example:

```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
```

Common generation strategies:

- `IDENTITY` – The database generates the value, commonly using an identity column.
- `SEQUENCE` – Uses a database sequence.
- `TABLE` – Uses a database table to maintain identifier values.
- `AUTO` – Allows the persistence provider to choose an appropriate strategy.

For our project, the generation strategy should be selected based on the database and schema design.

## 9. Difference Between @OneToMany and @ManyToOne

These annotations define relationships between entities.

### @ManyToOne

Many records can reference one record in another table.

Example:

Many policies may belong to one customer.

```java
@ManyToOne
@JoinColumn(name = "customer_id")
private Customer customer;
```

The `customer_id` foreign key is typically stored in the policies table.

### @OneToMany

One record can be associated with many records in another table.

Example:

One customer may have multiple policies.

```java
@OneToMany(mappedBy = "customer")
private List<Policy> policies;
```

The `mappedBy` attribute identifies the field that owns the relationship.

In a bidirectional relationship, `@ManyToOne` is generally the owning side because it contains the foreign key.

## 10. Difference Between FetchType.LAZY and FetchType.EAGER

Fetch types determine when related entity data is loaded from the database.

### FetchType.LAZY

Related data is loaded only when it is accessed.

Example:

```java
@OneToMany(mappedBy = "customer",
           fetch = FetchType.LAZY)
private List<Policy> policies;
```

Advantages:

- Avoids loading unnecessary related data.
- Can improve performance for large relationships.
- Helps reduce unnecessary database queries and data transfer.

Potential issue:

Accessing lazy-loaded data after the persistence context has closed may cause a `LazyInitializationException`.

### FetchType.EAGER

Related data is requested immediately when the entity is loaded.

Example:

```java
@ManyToOne(fetch = FetchType.EAGER)
private Customer customer;
```

Advantages:

- Related data is available immediately after loading the entity.

Disadvantages:

- May load unnecessary data.
- Can increase query complexity and memory usage.
- May cause performance issues when relationships are large or deeply nested.

Important: EAGER loading does not guarantee that Hibernate will use a single SQL JOIN. The provider may use separate queries depending on the mapping and query.

## 11. How a Java Object Becomes a Database Record

The following steps explain the persistence process:

1. Create a Java entity object.
2. Mark the class with `@Entity`.
3. Define its primary key using `@Id`.
4. Configure the database table and column mappings.
5. Obtain an entity through the JPA persistence context.
6. Persist the entity within a transaction.
7. Hibernate generates the required SQL.
8. JDBC sends the SQL to the database.
9. The database stores the record.

Example:

```java
Policy policy = new Policy();
policy.setPolicyNumber("POL-1001");
policy.setStatus("DRAFT");

entityManager.persist(policy);
```

When this operation is executed within a transaction, Hibernate manages the entity and eventually inserts the corresponding record into the database.

The SQL generated may look like:

```sql
INSERT INTO policies (policy_number, status)
VALUES ('POL-1001', 'DRAFT');
```

The exact SQL depends on the entity mapping and database configuration.

## 12. Summary

JPA defines the persistence standard, Hibernate implements that standard, and an entity represents a database record as a Java object.

The ORM process allows developers to work with Java objects while Hibernate handles the mapping and SQL execution.

In our Insurance Policy Management System, this will allow us to represent customers, policies, applications, and transactions as Java entities and persist them into relational database tables.