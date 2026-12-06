package com.personal;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.model.User;
import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.MediaRepository;
import com.personal.stream.domain.port.UserRepository;
import com.personal.stream.domain.port.WatchProgressRepository;
import io.micronaut.context.annotation.Property;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the playback progress endpoints end to end: save, read, the
 * per-user "continue watching" shelf, and edge cases. Requires a running Docker
 * daemon.
 */
@MicronautTest(transactional = false)
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
class ProgressApiIntegrationTest {

    private static final byte[] CONTENT = "0123456789".repeat(200).getBytes(StandardCharsets.UTF_8);

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    MediaRepository mediaRepository;

    @Inject
    WatchProgressRepository watchProgressRepository;

    @Inject
    UserRepository userRepository;

    @TempDir
    Path temp;

    private long mediaId;

    @BeforeEach
    void setUp() throws IOException {
        watchProgressRepository.deleteAll();
        mediaRepository.deleteAll();
        Path file = temp.resolve("movie.mp4");
        Files.write(file, CONTENT);
        mediaId = mediaRepository.save(
                new MediaItem(MediaType.FILM, "Test Movie", file.toString())).getId();
    }

    @Test
    void saveAndGetProgress() {
        String cookie = login();

        HttpResponse<?> put = client.toBlocking().exchange(
                HttpRequest.PUT("/api/progress/" + mediaId + "/movie.mp4",
                                Map.of("positionSeconds", 120, "durationSeconds", 600))
                        .contentType(io.micronaut.http.MediaType.APPLICATION_JSON)
                        .header("Cookie", cookie));
        assertEquals(HttpStatus.NO_CONTENT, put.getStatus());

        HttpResponse<Map> get = client.toBlocking().exchange(
                HttpRequest.GET("/api/progress/" + mediaId + "/movie.mp4").header("Cookie", cookie),
                Map.class);
        assertEquals(HttpStatus.OK, get.getStatus());
        assertEquals(120.0,
                ((Number) get.getBody().orElseThrow().get("positionSeconds")).doubleValue(), 0.001);

        HttpResponse<List<Map>> list = client.toBlocking().exchange(
                HttpRequest.GET("/api/progress").header("Cookie", cookie),
                Argument.listOf(Map.class));
        assertEquals(HttpStatus.OK, list.getStatus());
        List<Map> items = list.getBody().orElseThrow();
        assertEquals(1, items.size());
        assertEquals(mediaId, ((Number) items.get(0).get("mediaItemId")).longValue());
        assertEquals("movie.mp4", items.get(0).get("fileName"));
    }

    @Test
    void savingFinishedPositionClearsProgress() {
        String cookie = login();

        client.toBlocking().exchange(
                HttpRequest.PUT("/api/progress/" + mediaId + "/movie.mp4",
                                Map.of("positionSeconds", 595, "durationSeconds", 600))
                        .contentType(io.micronaut.http.MediaType.APPLICATION_JSON)
                        .header("Cookie", cookie));

        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(
                        HttpRequest.GET("/api/progress/" + mediaId + "/movie.mp4").header("Cookie", cookie)));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }

    @Test
    void progressIsIsolatedPerUser() {
        User other = userRepository.findByUsername("other")
                .orElseGet(() -> userRepository.save(
                        new User("other", "unused-hash", "ROLE_ADMIN", Instant.now())));
        watchProgressRepository.save(
                new WatchProgress(other.getId(), mediaId, "movie.mp4", 300, 600, Instant.now()));

        String cookie = login();

        HttpResponse<List<Map>> list = client.toBlocking().exchange(
                HttpRequest.GET("/api/progress").header("Cookie", cookie),
                Argument.listOf(Map.class));
        assertTrue(list.getBody().orElseThrow().isEmpty(),
                "another user's progress must not appear in the admin's shelf");
    }

    @Test
    void progressRequiresAuthentication() {
        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(HttpRequest.GET("/api/progress")));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
    }

    private String login() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "admin-pass-123"))
                        .contentType(io.micronaut.http.MediaType.APPLICATION_JSON));
        return response.getHeaders().getAll("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSION="))
                .map(c -> c.split(";", 2)[0])
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No SESSION cookie in " + response.getHeaders().getAll("Set-Cookie")));
    }
}
