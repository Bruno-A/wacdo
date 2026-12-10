# syntax=docker/dockerfile:1

# ---- Build stage -------------------------------------------------------------
FROM docker.io/library/eclipse-temurin:21-jdk AS build

WORKDIR /workspace

# Copy the wrapper first so the dependency layer is cached independently of the sources.
COPY gradlew gradlew
COPY gradle gradle
COPY settings.gradle build.gradle ./
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon --configuration runtimeClasspath > /dev/null

COPY src src
RUN ./gradlew bootJar --no-daemon

# ---- Runtime stage -----------------------------------------------------------
FROM docker.io/library/eclipse-temurin:21-jre AS runtime

# Run as a non-root user.
RUN groupadd --system wacdo && useradd --system --gid wacdo --home-dir /app wacdo
WORKDIR /app

COPY --from=build /workspace/build/libs/wacdo-*.jar app.jar
# The logs are written to /app/logs, which the Compose file mounts as a volume.
RUN mkdir -p /app/logs && chown -R wacdo:wacdo /app
USER wacdo

# The port is overridable with the SERVER_PORT environment variable.
EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"

# The actuator health endpoint is reachable without authentication; it is used by
# Docker and by any external load balancer to decide whether the container is alive.
# It answers 503 as soon as the application is down, so the container is reported
# as unhealthy instead of healthy.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget --quiet --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
