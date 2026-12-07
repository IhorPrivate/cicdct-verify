# syntax=docker/dockerfile:1
# One Dockerfile, three targets: build -> test (the CI gate) -> runtime (what we ship).

FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
# Wrapper and pom first: this layer is reused until the dependencies change
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests

# `docker build --target test .` runs the tests and the coverage check on the same sources
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp verify

# Runtime: JRE only, no sources, no Maven, not root
FROM eclipse-temurin:25-jre AS runtime
# curl is only for HEALTHCHECK: the Temurin image ships neither curl nor wget
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --user-group --uid 10001 app
WORKDIR /app
COPY --from=build /src/target/backend.jar app.jar
USER app
EXPOSE 8081
HEALTHCHECK --interval=10s --start-period=60s CMD curl -fsS http://localhost:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
