# Stage 1: Builder
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace

# Copy root pom.xml
COPY pom.xml .

# Copy discovery-service
COPY platform/discovery-service platform/discovery-service/

# Build with Maven
RUN mvn -DskipTests clean package

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy JAR from builder
COPY --from=builder /workspace/platform/discovery-service/target/discovery-service-*.jar app.jar

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD java -cp app.jar -Dspring.livenessprobe.enabled=true

# Expose port
EXPOSE 8761

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
