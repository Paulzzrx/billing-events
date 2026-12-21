# Build context = repository root (Gradle multi-project build).
# docker build -f services/notification-worker/Dockerfile -t notification-worker .

# ---- Stage 1: build the jar with the Gradle wrapper ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY services ./services
RUN chmod +x gradlew && ./gradlew :services:notification-worker:bootJar --no-daemon -x test

# ---- Stage 2: small runtime image with only the JRE and the jar ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 appuser
COPY --from=build /app/services/notification-worker/build/libs/notification-worker-*.jar app.jar
USER appuser
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
