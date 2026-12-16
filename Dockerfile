# ==========================================
# Stage 1: Build the Spring Boot application
# ==========================================
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /workspace

# Copy Maven Wrapper configuration and project descriptor
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Make Maven Wrapper executable
RUN chmod +x ./mvnw

# Copy application source code
COPY src/ src/

# Build executable Spring Boot JAR
# Tests are executed separately in the CI pipeline
RUN ./mvnw -B -ntp clean package -DskipTests


# ==========================================
# Stage 2: Run the Spring Boot application
# ==========================================
FROM eclipse-temurin:21-jre AS runtime

WORKDIR /app

# Create a dedicated non-root user
RUN groupadd --system spring && \
    useradd --system --gid spring --create-home --uid 10001 spring

# Create log directories and grant ownership to the application user
RUN mkdir -p /app/logs/archive && \
    chown -R spring:spring /app/logs

# Copy only the executable JAR from the builder
COPY --from=builder --chown=spring:spring \
    /workspace/target/insurance-policy-service-0.1.0-SNAPSHOT.jar \
    app.jar

# Run application with restricted privileges
USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
