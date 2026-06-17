# ─── Stage 1: Build ───────────────────────────────────────────────────────────
# Builds the bootJar inside the image, so no local Java/Gradle is required.
# NOTE: WORKDIR must NOT contain the substring "app" — the Clean Architecture
# plugin's validateStructure mangles module paths that collide with the work dir
# (e.g. /app + applications/app-service → broken path), so we use /workspace.
FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /workspace

# Copy the whole multi-module project (build/, .gradle/, .git/ excluded via .dockerignore)
COPY . .
RUN chmod +x gradlew

# Build only the application module's executable jar; tests run in CI, not here.
RUN ./gradlew :app-service:bootJar --no-daemon -x test

# ─── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:25-jre-alpine AS runtime
WORKDIR /app

# Run as a non-root user to avoid excessive container privileges
RUN addgroup -S appuser && adduser -S appuser -G appuser

# rootProject.name = 'franchise-api' → bootJar is named franchise-api.jar
COPY --from=builder /workspace/applications/app-service/build/libs/franchise-api.jar app.jar

USER appuser
EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70 -Djava.security.egd=file:/dev/./urandom"
ENTRYPOINT [ "/bin/sh", "-c", "java $JAVA_OPTS -jar app.jar" ]
