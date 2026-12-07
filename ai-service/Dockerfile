# syntax=docker/dockerfile:1
# One Dockerfile, three targets: build -> test (the CI gate) -> runtime (serves or trains).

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

# Runtime: JRE only, not root. `docker run IMAGE` serves, `docker run IMAGE train` trains.
FROM eclipse-temurin:25-jre AS runtime
# curl is only for HEALTHCHECK: the Temurin image ships neither curl nor wget.
# /model and /cache belong to the app user, so a fresh named volume inherits that owner.
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --user-group --uid 10001 app \
    && mkdir /model /cache && chown app:app /model /cache
WORKDIR /app
COPY --from=build /src/target/ai-service.jar app.jar
# The dataset ships with the image: the image alone can retrain (CT)
COPY data data
# Runtime downloads (ONNX model, DJL native libraries) go to one cache volume, not to HOME
ENV TRIAGE_MODEL_DIR=/model \
    SPRING_AI_EMBEDDING_TRANSFORMER_CACHE_DIRECTORY=/cache/onnx \
    DJL_CACHE_DIR=/cache/djl
VOLUME ["/model", "/cache"]
USER app
EXPOSE 8082
# Long start period: a cold cache means downloading the embedding model and native libraries
HEALTHCHECK --interval=10s --start-period=300s CMD curl -fsS http://localhost:8082/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
