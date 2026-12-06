package com.personal;

import com.personal.stream.application.library.ScanLibrary;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.context.annotation.Property;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Boots the full application against a Testcontainers PostgreSQL and exercises
 * the library scan + list flow end to end. Requires a running Docker daemon.
 */
@MicronautTest(transactional = false)
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
@Property(name = "library.films-dir", value = "build/libtest/films")
@Property(name = "library.series-dir", value = "build/libtest/series")
@Property(name = "library.music-dir", value = "build/libtest/music")
class LibraryApiIntegrationTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    ScanLibrary scanLibrary;

    @Inject
    MediaRepository mediaRepository;

    @BeforeAll
    static void seedLibrary() throws IOException {
        Path films = Path.of("build/libtest/films");
        Files.createDirectories(films.resolve("The Matrix (1999)"));
        Files.writeString(films.resolve("The Matrix (1999)/movie.mkv"), "fake");

        Path series = Path.of("build/libtest/series");
        Files.createDirectories(series.resolve("Breaking Bad"));
        Files.writeString(series.resolve("Breaking Bad/S01E01.mkv"), "fake");
    }

    @Test
    void scanAndListLibrary() {
        String cookie = login();

        int scanned = scanLibrary.run();
        assertTrue(scanned >= 2, "expected at least 2 scanned items, got " + scanned);

        HttpResponse<Map> all = client.toBlocking().exchange(
                HttpRequest.GET("/api/library").header("Cookie", cookie), Map.class);
        assertEquals(HttpStatus.OK, all.getStatus());
        Map body = all.getBody().orElseThrow();
        assertTrue(((Number) body.get("total")).longValue() >= 2, "expected total >= 2");
        List<?> items = (List<?>) body.get("items");
        assertTrue(items.size() >= 2, "expected items >= 2");

        HttpResponse<Map> films = client.toBlocking().exchange(
                HttpRequest.GET("/api/library?type=FILM").header("Cookie", cookie), Map.class);
        Map filmsBody = films.getBody().orElseThrow();
        assertTrue(((Number) filmsBody.get("total")).longValue() >= 1, "expected at least one film");
    }

    @Test
    void searchFiltersByTitle() {
        String cookie = login();
        mediaRepository.save(new MediaItem(com.personal.stream.domain.model.MediaType.FILM, "Inception", "/tmp/inception.mp4"));
        mediaRepository.save(new MediaItem(com.personal.stream.domain.model.MediaType.FILM, "Interstellar", "/tmp/interstellar.mp4"));

        HttpResponse<Map> response = client.toBlocking().exchange(
                HttpRequest.GET("/api/library?q=incept").header("Cookie", cookie), Map.class);

        assertEquals(HttpStatus.OK, response.getStatus());
        Map body = response.getBody().orElseThrow();
        List<?> items = (List<?>) body.get("items");
        assertEquals(1, items.size(), "expected exactly one search hit, got " + items.size());
        assertEquals("Inception", ((Map<?, ?>) items.get(0)).get("title"));
    }

    @Test
    void scanEndpointReturnsAccepted() {
        String cookie = login();

        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/api/library/scan", "").header("Cookie", cookie));

        assertEquals(HttpStatus.ACCEPTED, response.getStatus());
    }

    private String login() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "admin-pass-123"))
                        .contentType(MediaType.APPLICATION_JSON));
        return response.getHeaders().getAll("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSION="))
                .map(c -> c.split(";", 2)[0])
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No SESSION cookie in " + response.getHeaders().getAll("Set-Cookie")));
    }
}
