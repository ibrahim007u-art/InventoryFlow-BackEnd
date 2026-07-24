# =========================================================
# Stage 1: Build the Spring Boot application
# =========================================================
FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

# Copy Maven wrapper files and pom.xml first
COPY .mvn .mvn
COPY mvnw pom.xml ./

# Give execution permission to Maven Wrapper
RUN chmod +x mvnw

# Download Maven dependencies
RUN ./mvnw dependency:go-offline -DskipTests

# Copy the application source code
COPY src src

# Build the Spring Boot executable JAR
RUN ./mvnw clean package -DskipTests


# =========================================================
# Stage 2: Run the Spring Boot application
# =========================================================
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Create a non-root Linux user for better security
RUN useradd \
    --system \
    --uid 10001 \
    --create-home \
    appuser

# Copy the generated Spring Boot JAR
COPY --from=build /workspace/target/*.jar /app/app.jar

# Run the application as the non-root user
USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]