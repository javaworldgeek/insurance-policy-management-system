# Day 13 - Docker Compose and Networking

## 1. Introduction

Docker Compose is a tool for defining and managing multi-container applications using a YAML configuration file.

During Day 13, we used Docker Compose to run the Insurance Policy Management System (IPMS) Spring Boot application together with PostgreSQL.

The objective was to establish a consistent local deployment environment in which application services can communicate through Docker networking and database data remains persistent.

## 2. Learning Objectives

- Understand Docker Compose architecture.
- Define multiple services in a Compose file.
- Configure application and database containers.
- Understand Docker bridge networks.
- Understand Docker DNS and service-name resolution.
- Configure port mapping.
- Implement container health checks.
- Configure service dependencies.
- Understand Docker volumes and persistent storage.
- Validate communication between containers.

## 3. Why Docker Compose?

Without Docker Compose, we would need to manage each container independently using Docker commands.

For example, we would have to:

1. Create a Docker network.
2. Start PostgreSQL.
3. Configure database credentials.
4. Create persistent storage.
5. Start the Spring Boot application.
6. Configure application connectivity.
7. Check database readiness.
8. Manage container lifecycle independently.

Docker Compose allows us to define these resources in a single YAML file.

### Benefits

- Centralized configuration.
- Easier multi-container management.
- Reproducible environments.
- Simplified startup and shutdown.
- Service discovery.
- Health-check-based dependencies.
- Easier development and testing.

## 4. IPMS Docker Compose Architecture

Our Compose environment contains two primary services:

| Service | Responsibility |
|---|---|
| postgres | PostgreSQL 16 database |
| app | Spring Boot IPMS application |

Additional Compose resources:

- Network: `ipms-network`
- Volume: `ipms-postgres-data`
- Secret: `db_password`

Architecture:

```text
                  Host Machine
                       |
                 localhost:8080
                       |
                       v
                 IPMS Application
                   Container
                       |
                 ipms-network
                       |
                       v
                PostgreSQL Service
                   Container
                       |
                       v
                ipms-postgres-data
                  Named Volume
```

## 5. Our compose.yaml Configuration

The following configuration represents the Compose implementation used in our project.

```yaml
services:
  postgres:
    image: postgres:16-alpine
    container_name: ipms-postgres
    environment:
      POSTGRES_DB: insurance_db
      POSTGRES_USER: ${DB_USERNAME}
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - source: db_password
        target: db_password
    volumes:
      - postgres-data:/var/lib/postgresql/data
    networks:
      - ipms-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $${POSTGRES_USER} -d $${POSTGRES_DB}"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 10s
    restart: unless-stopped

  app:
    image: insurance-policy-service:0.1.0-snapshot-multistage
    container_name: ipms-app
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/insurance_db
      SPRING_DATASOURCE_USERNAME: ${DB_USERNAME}
    secrets:
      - source: db_password
        target: spring.datasource.password
    depends_on:
      postgres:
        condition: service_healthy
    networks:
      - ipms-network
    restart: unless-stopped

volumes:
  postgres-data:
    name: ipms-postgres-data

networks:
  ipms-network:
    name: ipms-network
    driver: bridge

secrets:
  db_password:
    file: ./secrets/db_password.txt
```

## 6. Understanding the PostgreSQL Service

The PostgreSQL service uses:

`postgres:16-alpine`

Important configuration:

- Database: `insurance_db`
- Username: supplied through `DB_USERNAME`.
- Password: supplied through a Docker secret.
- Data directory: `/var/lib/postgresql/data`
- Network: `ipms-network`.

The database password is not hardcoded in the Compose file.

The PostgreSQL image supports `POSTGRES_PASSWORD_FILE`, allowing the password to be read from the mounted secret file.

## 7. Understanding the Application Service

The application service uses our locally built IPMS Docker image.

Important configuration:

```yaml
environment:
  SPRING_PROFILES_ACTIVE: docker
  SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/insurance_db
  SPRING_DATASOURCE_USERNAME: ${DB_USERNAME}
```

The active Spring profile is `docker`.

The database URL uses:

`postgres`

This is the Compose service name.

We do not use `localhost` for database communication inside the application container because localhost refers to the application container itself.

## 8. Docker Bridge Networking

Docker bridge networking allows containers to communicate over an isolated virtual network.

We created:

`ipms-network`

Network driver:

`bridge`

Both the application and PostgreSQL containers connect to this network.

### Network inspection

```powershell
docker network ls
docker network inspect ipms-network
```

During our validation, Docker reported:

- Network subnet: `172.18.0.0/16`
- Gateway: `172.18.0.1`
- Application IP at the time: `172.18.0.3`
- PostgreSQL IP at the time: `172.18.0.2`

Container IP addresses can change when containers are recreated.

Therefore, application configuration should use service names rather than hardcoded IP addresses.

## 9. Docker DNS and Service Discovery

Docker provides internal DNS resolution for containers connected to the same user-defined network.

In our implementation:

`postgres` resolves to the PostgreSQL container.

The application connects using:

`jdbc:postgresql://postgres:5432/insurance_db`

We verified name resolution from the application container:

```bash
getent hosts postgres
```

We also tested TCP connectivity to PostgreSQL from the application container.

This confirmed that the application could reach PostgreSQL through the Docker network.

### Important distinction

- `localhost`: current container or host, depending on where the command executes.
- `postgres`: PostgreSQL Compose service.
- `5432`: PostgreSQL internal listening port.

## 10. Port Mapping

Port mapping exposes a container port through the host machine.

Our application configuration:

```yaml
ports:
  - "8080:8080"
```

The format is:

`HOST_PORT:CONTAINER_PORT`

Therefore:

- Host port: 8080
- Container port: 8080

We access the application from Windows using:

`http://localhost:8080`

PostgreSQL does not have a published host port in our Compose configuration.

The application can still access PostgreSQL through the internal Docker network.

This reduces unnecessary database exposure to the host network.

## 11. Docker Health Checks

A container being in the running state does not necessarily mean its application is ready.

For PostgreSQL, we configured:

```yaml
healthcheck:
  test: ["CMD-SHELL", "pg_isready -U $${POSTGRES_USER} -d $${POSTGRES_DB}"]
  interval: 10s
  timeout: 5s
  retries: 5
  start_period: 10s
```

### Explanation

| Property | Meaning |
|---|---|
| test | Command used to check readiness |
| interval | Time between checks |
| timeout | Maximum time allowed for a check |
| retries | Number of failures before unhealthy status |
| start_period | Initial startup grace period |

The doubled dollar sign is intentional.

`$$` prevents Compose from interpolating the variable and allows the variable to be expanded inside the container.

## 12. depends_on and Startup Ordering

The application depends on PostgreSQL.

We configured:

```yaml
depends_on:
  postgres:
    condition: service_healthy
```

This tells Compose to wait for PostgreSQL's health check to succeed before starting the application.

### Important distinction

`depends_on` with `service_healthy` controls startup ordering.

It does not automatically guarantee that the application will recover from every database outage after startup.

Production applications should also implement appropriate connection retry and recovery behavior.

## 13. Docker Volumes and Persistent Storage

Containers are replaceable runtime instances.

Database data should not be stored only in a container's writable filesystem.

We created a named volume:

`ipms-postgres-data`

It is mounted at:

`/var/lib/postgresql/data`

Configuration:

```yaml
volumes:
  postgres-data:
    name: ipms-postgres-data
```

Service mount:

```yaml
volumes:
  - postgres-data:/var/lib/postgresql/data
```

### Why use a named volume?

1. Database data survives container recreation.
2. Storage lifecycle is independent of the database container.
3. Data can be managed separately from application deployment.
4. It simplifies local development and testing.

### Validation

We verified that PostgreSQL data remained available after restarting and recreating the PostgreSQL container.

We also successfully executed database queries after recreation.

**Important:** Never use `docker compose down -v` casually. The `-v` option removes Compose-managed named volumes and can delete database data.

## 14. Docker Compose Commands Used

### Validate configuration

```powershell
docker compose config
```

Checks the Compose configuration and resolves supported environment substitutions.

### Start services

```powershell
docker compose up -d
```

Creates and starts services in detached mode.

### Check service status

```powershell
docker compose ps
```

### View application logs

```powershell
docker compose logs -f app
```

### View database logs

```powershell
docker compose logs -f postgres
```

### Restart the application

```powershell
docker compose restart app
```

### Stop services

```powershell
docker compose stop
```

### Start existing services

```powershell
docker compose start
```

### Recreate services

```powershell
docker compose up -d --force-recreate
```

Use destructive volume-removal commands only when intentionally resetting the database.

## 15. Container Communication Validation

We validated the following:

1. Both containers were attached to `ipms-network`.
2. Docker DNS resolved `postgres`.
3. The application container could establish a TCP connection to PostgreSQL.
4. HikariCP established a PostgreSQL connection.
5. Spring Boot completed application startup.
6. The application health endpoint returned `UP`.

Health endpoint:

`http://localhost:8080/actuator/health`

The successful connection demonstrated that the application was using Docker networking correctly.

## 16. Troubleshooting

### Application cannot connect to PostgreSQL

Check the service status:

```powershell
docker compose ps
```

Inspect PostgreSQL logs:

```powershell
docker compose logs postgres
```

Check the database service health:

```powershell
docker inspect ipms-postgres
```

Verify the JDBC URL uses:

`jdbc:postgresql://postgres:5432/insurance_db`

Do not use localhost inside the application container.

### PostgreSQL is unhealthy

Check:

- Database startup logs.
- Database credentials.
- Health-check command.
- Database initialization.
- Secret mount configuration.

### Port 8080 is already allocated

Check the Windows host port:

```powershell
netstat -ano | findstr :8080
```

Choose another available host port if necessary.

For example:

```yaml
ports:
  - "8081:8080"
```

### Database data appears missing

Inspect the volume:

```powershell
docker volume ls
docker volume inspect ipms-postgres-data
```

Confirm that the correct named volume is mounted.

Avoid creating a new volume unintentionally or removing the existing volume.

## 17. Key Learnings

1. Docker Compose manages multiple related containers.
2. Compose YAML provides centralized deployment configuration.
3. Bridge networking enables container communication.
4. Docker DNS resolves service names.
5. Containers should use service names instead of fixed IP addresses.
6. Port mapping exposes selected container services to the host.
7. Health checks provide readiness information.
8. `depends_on` with `service_healthy` improves startup sequencing.
9. Named volumes preserve database data.
10. Database persistence must be managed independently of application containers.

## 18. Conclusion

We successfully configured Docker Compose for the IPMS application and PostgreSQL database.

The application and database communicate through the `ipms-network` bridge network. Docker DNS provides service-name resolution, PostgreSQL health checks control application startup ordering, and a named volume preserves database data.

This implementation provides a repeatable local multi-container environment and establishes the foundation for container-based deployment.
