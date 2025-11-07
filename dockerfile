# STAGE 1: The "Builder"
# We use an official Maven image that already has Java 17
FROM maven:3.9-eclipse-temurin-17 AS builder

# Set the working directory for the build
WORKDIR /build

# Copy just the pom.xml and the .mvn wrapper first
# This lets Docker cache the dependencies (smart!)
COPY .mvn/ .mvn
COPY mvnw pom.xml ./

# Download all dependencies
RUN ./mvnw dependency:go-offline

# Copy the rest of your source code
COPY src ./src

# Build the application!
# This runs inside the container using its own Java 17
# We skip tests to make the build faster
RUN ./mvnw package -DskipTests

# ---
# STAGE 2: The "Runner"
# We start from a minimal Java 17 runtime, not the full JDK/Maven
FROM eclipse-temurin:17-jre-jammy

# Set the working directory for the app
WORKDIR /app

# Copy the final .jar file from the "builder" stage
# The pom.xml defines the artifactId as "demo"
COPY --from=builder /build/target/demo-0.0.1-SNAPSHOT.jar app.jar

# Tell Docker what command to run when the container starts
ENTRYPOINT ["java", "-jar", "app.jar"]