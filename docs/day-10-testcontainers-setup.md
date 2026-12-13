# Day 10 - Testcontainers Setup and Configuration

## 1. Overview

Day 10 introduces Testcontainers into the Insurance Policy Management System.

The objective is to execute integration tests against a real PostgreSQL database running inside a Docker container rather than depending on a manually installed local database.

Testcontainers provides disposable infrastructure for automated testing. Containers are started for tests and stopped after execution.

## 2. Objectives

- Understand Testcontainers and its purpose.
- Verify Docker Desktop availability.
- Configure PostgreSQL as a test container.
- Integrate Testcontainers with Spring Boot.
- Configure automatic database connection using `@ServiceConnection`.
- Execute integration tests against PostgreSQL.
- Reduce dependency on locally configured test databases.

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.2.0 | Application framework |
| Docker Desktop | Container runtime |
| Testcontainers 2.0.5 | Disposable test infrastructure |
| PostgreSQL 16 | Integration test database |
| JUnit 5 | Test execution framework |
| Spring Boot Test | Spring integration testing |
| Maven | Dependency and build management |

## 4. Why Testcontainers?

Traditional repository integration tests may depend on a locally installed database.

This creates several challenges:

- Developers need to configure databases individually.
- Database versions may differ between environments.
- Test data can interfere with existing data.
- CI environments need additional database setup.
- Tests may behave differently across machines.

Testcontainers addresses these challenges by starting a database container specifically for test execution.

The tests can use an isolated PostgreSQL instance with a known database name, username, password, and version.

## 5. Docker Environment Setup

Docker Desktop is required to run PostgreSQL containers.

The development environment was verified using:

```powershell
docker --version
docker info
docker ps
docker run --rm hello-world
```

Verification results:

- Docker CLI version: 27.3.1
- Docker Engine: Running
- Docker context: desktop-linux
- Container runtime: Docker Desktop with WSL2
- Hello World container: Successfully executed

## 6. Maven Dependencies

The following test dependencies were added to `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-postgresql</artifactId>
    <scope>test</scope>
</dependency>
```

These dependencies provide:

- Spring Boot integration with Testcontainers.
- JUnit Jupiter integration.
- PostgreSQL container support.

The existing Spring Boot testing and JPA testing dependencies are retained.

## 7. PostgreSQL Testcontainer Configuration

The PostgreSQL container configuration is located in:

`src/test/java/com/company/insurance/config/TestcontainersConfiguration.java`

The configuration is defined as:

```java
package com.company.insurance.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:16-alpine")
                .withDatabaseName("insurance_test_db")
                .withUsername("test_user")
                .withPassword("test_password");
    }
}
```

### Configuration explanation

- `@TestConfiguration` identifies configuration intended for tests.
- `@Bean` registers the PostgreSQL container in the Spring test context.
- `@ServiceConnection` allows Spring Boot to derive database connection details from the container.
- `PostgreSQLContainer` defines the PostgreSQL Docker container.
- `postgres:16-alpine` specifies the PostgreSQL image.
- `withDatabaseName()` configures the test database.
- `withUsername()` and `withPassword()` configure test credentials.

The configuration is placed under `src/test`, so it does not become part of the production application configuration.

## 8. Automatic Database Connection

Spring Boot's `@ServiceConnection` integration provides connection details from the running PostgreSQL container.

This avoids hardcoding container host ports in test configuration.

The container provides the connection details required by the Spring Boot datasource.

The test database is:

- Database: `insurance_test_db`
- Username: `test_user`
- Password: `test_password`
- PostgreSQL image: `postgres:16-alpine`

These credentials are only for the disposable test database.

## 9. Container Connectivity Verification

A dedicated test named `PostgresContainerConnectionTest` verifies that Spring Boot can connect to PostgreSQL.

The test executes:

```sql
SELECT current_database()
```

It verifies that the connected database is:

`insurance_test_db`

This confirms that the application test context is using the PostgreSQL container.

## 10. Running the Tests

Run the PostgreSQL container connectivity test:

```powershell
mvn -Dtest=PostgresContainerConnectionTest test
```

Run all tests:

```powershell
mvn test
```

Run the complete verification lifecycle:

```powershell
mvn clean verify
```

Docker Desktop must be running before executing tests that require Testcontainers.

## 11. Benefits

- Consistent PostgreSQL test environment.
- Reduced dependency on local database installation.
- Isolated test database.
- Repeatable integration testing.
- Better alignment between local development and CI environments.
- Automatic database connection configuration through Spring Boot.

## 12. Conclusion

Day 10 introduced PostgreSQL Testcontainers into the Insurance Policy Management System.

Docker provides the container runtime, Testcontainers manages the disposable PostgreSQL instance, and Spring Boot integrates with the container through `@ServiceConnection`.

This establishes the foundation for repository, service, and controller integration testing against a real PostgreSQL database.