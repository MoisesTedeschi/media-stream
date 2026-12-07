# Stream — Micronaut media server runtime image.
#
# Build the application jar on the host first, then build the image:
#   ./gradlew shadowJar
#   docker compose up -d --build
FROM eclipse-temurin:25-jre

# ffmpeg/ffprobe drive HLS transcoding and media probing; curl backs the healthcheck.
RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg curl \
    && rm -rf /var/lib/apt/lists/*

# Run unprivileged: the app only reads the mounted media (read-only) and writes
# transient HLS segments under /tmp.
RUN groupadd --system stream && useradd --system --gid stream stream

WORKDIR /app
COPY --chown=stream:stream build/libs/*-all.jar app.jar

USER stream
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
