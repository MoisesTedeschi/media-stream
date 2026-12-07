# Stream

Personal, single-user media streaming server (Java 25 · Micronaut · PostgreSQL ·
FFmpeg). Serves films, series and music you own over HTTP with range requests
and on-the-fly HLS transcoding.

## Run with Docker

Prerequisites: Docker with the Compose plugin, and the media you want to serve.

```sh
cp .env.example .env       # set POSTGRES_PASSWORD and ADMIN_PASSWORD
./gradlew shadowJar        # build the jar the image bundles
docker compose up -d --build
```

Open http://localhost:8080 and sign in with `ADMIN_USERNAME` / `ADMIN_PASSWORD`
(default `admin`). Mount your media by editing `docker-compose.yml` or setting
`LIBRARY_FILMS_DIR` / `LIBRARY_SERIES_DIR` / `LIBRARY_MUSIC_DIR` in `.env`.

- The database runs in a `postgres:16-alpine` container; data persists in the
  `pgdata` volume and migrations apply automatically on startup.
- Media is mounted **read-only**; the server never modifies it.
- `ffmpeg`/`ffprobe` ship inside the image for probing and HLS transcoding.

### Build & test (development)

```sh
./gradlew test            # unit tests
./gradlew integrationTest # requires a running Docker daemon
./gradlew e2eTest         # requires Docker + Playwright Chromium
```

### Metrics (Prometheus)

Micrometer metrics are exported in Prometheus text format at `/prometheus`, with
the JSON listing at `/metrics`. Both require an authenticated session (log in and
pass the `SESSION` cookie); `/health` stays public for the Docker healthcheck.

Business metrics (on top of the built-in JVM/HTTP metrics):

- `media_stream_play_requests_total` — direct play requests served.
- `media_stream_hls_transcodes_total{result="success|failure"}` — on-the-fly
  HLS transcodes, by outcome.
- `media_stream_hls_transcode_duration_seconds` — transcode wall-clock duration.

A scraper needs the session cookie; the app does not enable HTTP Basic auth, so
pointing a standalone Prometheus at it requires either adding a token/basic-auth
filter or leaving the endpoints as-is and scraping through an authenticated
proxy.

### Backup & restore

All app data (users, profiles, library metadata, favorites, watch progress)
lives in PostgreSQL; your media files on disk are never modified or backed up
by this.

```sh
bash scripts/backup.sh
```

Writes a plain-SQL dump to `backups/stream-YYYYMMDD-HHMMSS.sql` and keeps the 7
most recent. Override with `DB_NAME`, `DB_USER`, `BACKUP_DIR`, `KEEP`.

To restore:

```sh
docker compose stop app
docker compose exec -T db psql -U stream -d stream \
  -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
docker compose exec -T db psql -U stream -d stream < backups/stream-....sql
docker compose start app
```

The dump includes the `app_user` table, so the restored admin account has
whatever password hash was in effect when the backup was taken (set via
`ADMIN_PASSWORD` at the time).

---

## Micronaut 5.2.8 Documentation

- [User Guide](https://docs.micronaut.io/5.2.8/guide/index.html)
- [API Reference](https://docs.micronaut.io/5.2.8/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/5.2.8/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)
---

- [Micronaut Gradle Plugin documentation](https://micronaut-projects.github.io/micronaut-gradle-plugin/latest/)
- [GraalVM Gradle Plugin documentation](https://graalvm.github.io/native-build-tools/latest/gradle-plugin.html)
- [Shadow Gradle Plugin](https://gradleup.com/shadow/)
## Feature management documentation


- [Micronaut Management documentation](https://docs.micronaut.io/latest/guide/index.html#management)


## Feature security-session documentation


- [Micronaut Security Session documentation](https://micronaut-projects.github.io/micronaut-security/latest/guide/index.html#session)


## Feature security documentation


- [Micronaut Security documentation](https://micronaut-projects.github.io/micronaut-security/latest/guide/index.html)


## Feature openapi documentation


- [Micronaut OpenAPI Support documentation](https://micronaut-projects.github.io/micronaut-openapi/latest/guide/index.html)


- [https://www.openapis.org](https://www.openapis.org)


## Feature http-client documentation


- [Micronaut HTTP Client documentation](https://docs.micronaut.io/latest/guide/index.html#nettyHttpClient)


## Feature mockito documentation


- [https://site.mockito.org](https://site.mockito.org)


## Feature flyway documentation


- [Micronaut Flyway Database Migration documentation](https://micronaut-projects.github.io/micronaut-flyway/latest/guide/index.html)


- [https://flywaydb.org/](https://flywaydb.org/)


## Feature validation documentation


- [Micronaut Validation documentation](https://micronaut-projects.github.io/micronaut-validation/latest/guide/)


## Feature serialization-jackson documentation


- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)


## Feature testcontainers documentation


- [https://www.testcontainers.org/](https://www.testcontainers.org/)


## Feature jdbc-hikari documentation


- [Micronaut Hikari JDBC Connection Pool documentation](https://micronaut-projects.github.io/micronaut-sql/latest/guide/index.html#jdbc)


## Feature micronaut-aot documentation


- [Micronaut AOT documentation](https://micronaut-projects.github.io/micronaut-aot/latest/guide/)


