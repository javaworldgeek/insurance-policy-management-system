# Day 13 - Container Configuration and Security

## 1. Introduction

Application configuration and security are important considerations when deploying applications inside containers.

An application should not depend on hardcoded environment-specific values. Database credentials, connection URLs, active profiles, and other deployment settings should be supplied externally.

During Day 13, we externalized IPMS configuration, introduced a Docker-specific Spring profile, configured Docker secrets, and implemented non-root container execution.

## 2. Learning Objectives

- Understand externalized application configuration.
- Understand Spring Boot profiles.
- Configure Docker-specific properties.
- Use environment variables for deployment configuration.
- Understand Docker secrets.
- Integrate Docker secrets with Spring Boot configuration.
- Protect sensitive files from source control.
- Understand container user privileges.
- Identify important container security practices.

## 3. Why Externalized Configuration?

Consider the database URL:

`jdbc:postgresql://localhost:5432/insurance_db`

This may work when running the application directly on the developer's machine.

However, when the application runs inside Docker, PostgreSQL is another container.

The application must connect using the Docker service name:

`jdbc:postgresql://postgres:5432/insurance_db`

Hardcoding different URLs for every environment makes the application difficult to maintain.

Externalized configuration allows the same application artifact to run in different environments with different settings.

### Benefits

1. Environment-independent application builds.
2. Easier configuration management.
3. Better separation of code and deployment settings.
4. Reduced risk of exposing credentials.
5. Easier promotion between environments.

## 4. Spring Boot Profiles

Spring Boot profiles allow environment-specific configuration.

For IPMS, we introduced a Docker profile.

Configuration file:

`src/main/resources/application-docker.yaml`

The Docker profile is activated using:

```yaml
environment:
  SPRING_PROFILES_ACTIVE: docker
```

This tells Spring Boot to load the Docker-specific configuration in addition to the standard application configuration.

### Why profiles?

Different environments may require different:

- Database URLs.
- Database credentials.
- Logging settings.
- Connection pool settings.
- Integration endpoints.
- Feature configuration.

Profiles allow these differences without changing application source code.

## 5. Docker Profile Configuration

Our `application-docker.yaml`:

```yaml
# ==========================================
# DOCKER ENVIRONMENT CONFIGURATION
# ==========================================

spring:
  config:
    import: "configtree:/run/secrets/"

  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://postgres:5432/insurance_db}
    username: ${SPRING_DATASOURCE_USERNAME}
    driver-class-name: org.postgresql.Driver

    hikari:
      pool-name: InsuranceHikariPool
      maximum-pool-size: 10
      minimum-idle: 2
      connection-timeout: 30000
```

### Configuration explanation

**Config tree**

```yaml
spring:
  config:
    import: "configtree:/run/secrets/"
```

Spring Boot imports configuration properties from files located in `/run/secrets/`.

Each filename represents a property name, and the file contents represent its value.

For example:

`/run/secrets/spring.datasource.password`

provides the property:

`spring.datasource.password`

**Datasource URL**

```yaml
url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://postgres:5432/insurance_db}
```

The application reads the URL from an environment variable.

A default value is provided for the Docker service-name-based connection.

**Datasource username**

```yaml
username: ${SPRING_DATASOURCE_USERNAME}
```

The username is supplied externally.

**HikariCP**

The configuration defines:

- Pool name: `InsuranceHikariPool`
- Maximum pool size: 10
- Minimum idle connections: 2
- Connection timeout: 30 seconds

These values are the settings used in our Docker profile, not universal production recommendations.

## 6. Environment Variables

Environment variables provide runtime configuration to containers.

Our application service uses:

```yaml
environment:
  SPRING_PROFILES_ACTIVE: docker
  SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/insurance_db
  SPRING_DATASOURCE_USERNAME: ${DB_USERNAME}
```

The values are injected when the container starts.

### Important distinction

Environment variables are suitable for non-sensitive deployment configuration.

Passwords and other sensitive values should use an appropriate secret-management mechanism rather than being embedded in source files or Docker image layers.

Environment variables may also be visible through container inspection or process environments, depending on how they are supplied.

## 7. Docker Secrets

Docker secrets provide a mechanism for delivering sensitive values to containers as mounted files.

We used a local secret file:

`secrets/db_password.txt`

The Compose configuration:

```yaml
secrets:
  db_password:
    file: ./secrets/db_password.txt
```

The PostgreSQL service uses:

```yaml
environment:
  POSTGRES_PASSWORD_FILE: /run/secrets/db_password
```

The application service uses:

```yaml
secrets:
  - source: db_password
    target: spring.datasource.password
```

The target filename is important because Spring Boot's config tree import maps the filename to a configuration property.

## 8. How Spring Boot Reads the Database Password

The configuration flow is:

```text
Local Secret File
       |
       v
Docker Compose Secret
       |
       v
/run/secrets/
       |
       v
spring.datasource.password
       |
       v
Spring Boot Configuration
       |
       v
HikariCP DataSource
       |
       v
PostgreSQL
```

The application does not need the database password hardcoded in `application-docker.yaml`.

Spring Boot reads the mounted file through its config tree support.

This keeps the credential separate from the application image.

## 9. Local Secret File Protection

We created the secret file from the existing PowerShell environment variable without printing its value.

The file is located at:

`secrets/db_password.txt`

We also configured Git exclusions.

Important `.gitignore` entries:

```gitignore
.env
.env.*
!.env.example
secrets/
```

This prevents local environment and secret files from being committed accidentally.

The Docker build context is also restricted through `.dockerignore`.

### Important security practices

- Never commit actual passwords.
- Never paste passwords into logs or screenshots.
- Never hardcode credentials in Dockerfiles.
- Never include secret files in application images.
- Use separate credentials for different environments.
- Rotate credentials when required.
- Restrict access to secret files.

## 10. Local Docker Secrets Limitations

Our local environment used Docker Desktop on Windows with file-backed Compose secrets.

Although the secret was mounted read-only and the application successfully consumed it, Windows file-backed secret mounts did not provide the same permission behavior as a production Linux secret-management environment.

The observed container file permissions were more permissive than the intended production security model.

Therefore, this implementation should be considered a local learning and functional configuration exercise.

For production environments, use an appropriate platform-specific secret-management solution, such as:

- Kubernetes Secrets with suitable encryption and access controls.
- Docker Swarm secrets.
- Cloud secret managers.
- External enterprise secret-management platforms.

Do not assume that a local Docker Desktop file-backed secret has the same security guarantees as an orchestrator-managed production secret.

## 11. Non-Root Application Execution

Our Dockerfile creates a dedicated application user:

```dockerfile
RUN groupadd --system spring && \
    useradd --system --gid spring --create-home --uid 10001 spring
```

The runtime image switches to:

```dockerfile
USER spring
```

The application therefore executes as a non-root user.

### Why is this important?

If an application process is compromised, unnecessary root privileges can increase the impact.

A dedicated application user provides a more restricted execution context.

We verified:

- Runtime username: `spring`
- UID: `10001`
- Working directory: `/app`

## 12. Protecting the Docker Build Context

The `.dockerignore` file controls which files are sent to the Docker daemon.

Our configuration uses an allowlist:

```text
*
!pom.xml
!mvnw
!.mvn/
!.mvn/**
!src/
!src/**
!Dockerfile
!.dockerignore
```

This limits the build context to the files required to build the application.

As a result, local `.env` and `secrets/` files are not included in the image build context.

This is an additional protection against accidental credential exposure.

## 13. Container Security Checklist

| Security area | IPMS implementation |
|---|---|
| Non-root runtime | Implemented |
| JRE-based runtime | Implemented |
| Multi-stage build | Implemented |
| Externalized database URL | Implemented |
| Externalized username | Implemented |
| Password supplied through secret file | Implemented |
| Secret files excluded from Git | Implemented |
| Restricted Docker build context | Implemented |
| Image vulnerability scanning | Future enhancement |
| Image signing | Future enhancement |
| Production secret manager | Future enhancement |
| Runtime resource restrictions | Future enhancement |

## 14. Validation Performed

We validated the following:

1. Docker profile activation.
2. Spring Boot config tree import.
3. Database password delivery through a mounted secret.
4. PostgreSQL initialization using `POSTGRES_PASSWORD_FILE`.
5. Application database connectivity.
6. HikariCP connection establishment.
7. Non-root application execution.
8. Git exclusion of `.env` and `secrets/`.
9. Application health endpoint.

The GHCR image was also started with the secret mounted at:

`/run/secrets/spring.datasource.password`

The application successfully started and connected to the existing PostgreSQL container.

## 15. Troubleshooting

### Spring Boot cannot resolve database password

Check:

- Whether the secret is mounted.
- Whether the mounted filename is correct.
- Whether `configtree:/run/secrets/` is imported.
- Whether the Docker profile is active.

The expected property file is:

`/run/secrets/spring.datasource.password`

Do not print the password while troubleshooting.

### Database authentication fails

Check:

- Database username.
- Secret file availability.
- PostgreSQL initialization configuration.
- Whether the application and PostgreSQL use matching credentials.

Avoid displaying credential values in command output.

### Docker profile is not activated

Inspect the container configuration and application logs.

Verify:

`SPRING_PROFILES_ACTIVE=docker`

### Secret file is missing

Verify the file exists without reading its contents:

```powershell
Test-Path .\secrets\db_password.txt
```

## 16. Future Security Enhancements

The following improvements can be considered beyond the current Day 13 scope:

1. Integrate a cloud secret manager.
2. Introduce automated image vulnerability scanning.
3. Implement image signing and verification.
4. Apply container CPU and memory limits.
5. Add read-only root filesystem where compatible.
6. Define a container security policy.
7. Introduce credential rotation automation.
8. Use environment-specific database accounts.
9. Apply least-privilege database permissions.
10. Centralize audit and security logging.

## 17. Key Learnings

1. Externalized configuration separates application code from deployment settings.
2. Spring profiles support environment-specific configuration.
3. Environment variables are useful for non-sensitive runtime settings.
4. Docker secrets deliver sensitive values through mounted files.
5. Spring Boot config tree support maps filenames to properties.
6. Git and Docker ignore files help prevent accidental secret exposure.
7. Non-root execution reduces unnecessary privileges.
8. Local Docker Desktop secret behavior should not be assumed to provide production-grade security.
9. Production deployments need platform-appropriate secret management.
10. Security must be considered throughout the container lifecycle.

## 18. Conclusion

We externalized IPMS database configuration, introduced a Docker-specific Spring profile, and configured Docker secrets for database password delivery.

The Spring Boot application reads the password from a mounted secret file using config tree support.

We also configured a dedicated non-root runtime user and restricted the Docker build context.

These changes establish a foundation for safer container configuration while identifying the additional controls required for production-grade deployment.
