# Java Data Type Decisions

## 1. Purpose

This document records the Java data types selected for the PostgreSQL columns in the Insurance Policy Management System.

The objective is to maintain type consistency between the database schema and the Java entity model.

## 2. Data Type Mapping

| PostgreSQL Type | Java Type | Decision |
|---|---|---|
| UUID | UUID | Used for primary keys and UUID foreign keys |
| VARCHAR | String | Used for names, codes, numbers, and status values |
| TEXT | String | Used for longer text fields |
| BOOLEAN | Boolean | Used for true/false fields |
| INTEGER | Integer | Used for integer values |
| BIGINT | Long | Used for large integer values |
| NUMERIC(12,2) | BigDecimal | Used for financial amounts such as premiums |
| DATE | LocalDate | Used for policy and application dates |
| TIMESTAMP | LocalDateTime | Used for audit timestamps and event timestamps |

## 3. Financial Data

The premium field is mapped to `BigDecimal`.

Financial values must not use `float` or `double` because binary floating-point representation can introduce precision and rounding issues.

The Java mapping preserves the precision and scale defined in PostgreSQL.

## 4. Identifier Data

UUID columns are mapped to Java's `UUID` type.

This provides type safety and avoids treating identifiers as arbitrary strings.

## 5. Date and Time Data

Date-only database columns are mapped to `LocalDate`.

Timestamp columns without timezone information are mapped to `LocalDateTime`.

Timezone-aware database columns must use an appropriate Java time type, such as `OffsetDateTime`, based on the schema.

## 6. Relationship Data

Foreign-key columns are represented through JPA entity relationships where appropriate.

For example, the `customer_id` foreign key in `policy_applications` is represented by a `Customer` reference using `@ManyToOne`.

## 7. Conclusion

The selected Java types are aligned with the PostgreSQL data types.

These decisions improve type safety, maintainability, and correctness when Hibernate maps Java entities to database records.