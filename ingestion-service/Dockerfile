# =========================
# Step 1: Build the JAR
# =========================
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy pom.xml and download dependencies first (to leverage Docker cache)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy the source and build the project
COPY src ./src
RUN mvn clean package -DskipTests

# =========================
# Step 2: Create Runtime Image
# =========================
FROM eclipse-temurin:21-jre
WORKDIR /app

# Install curl for health checks
RUN apt-get update && \
    apt-get install -y --no-install-recommends curl && \
    rm -rf /var/lib/apt/lists/*

# Copy the JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

# Create logs directory (to avoid errors when logging to file)
RUN mkdir -p /app/logs

# Expose application port
EXPOSE 8080

# Healthcheck for container (optional)
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
