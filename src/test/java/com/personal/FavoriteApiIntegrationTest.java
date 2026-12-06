package com.personal;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.context.annotation.Property;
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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Exercises the favorites endpoints end to end: add, list (inline flag and the
 * favorites-only filter), remove, and edge cases. Requires a running Docker
 * daemon.
 */
@MicronautTest(transactional = false)
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
class FavoriteApiIntegrationTest {

    private static final byte[] CONTENT = "0123456789".repeat(200).getBytes(StandardCharsets.UTF_8);

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    MediaRepository mediaRepository;

    @Inject
    FavoriteRepository favoriteRepository;

    @TempDir
    Path temp;

    private long mediaId;

    @BeforeEach
    void setUp() throws IOException {
        favoriteRepository.deleteAll();
        mediaRepository.deleteAll();
        Path file = temp.resolve("movie.mp4");
        Files.write(file, CONTENT);
        mediaId = mediaRepository.save(
                new MediaItem(MediaType.FILM, "Test Movie", file.toString())).getId();
    }

    @Test
    void addAndListFavorite() {
        String cookie = login();

        HttpResponse<?> put = client.toBlocking().exchange(
                HttpRequest.PUT("/api/favorites/" + mediaId, "").header("Cookie", cookie));
        assertEquals(HttpStatus.NO_CONTENT, put.getStatus());

        HttpResponse<Map> library = client.toBlocking().exchange(
                HttpRequest.GET("/api/library").header("Cookie", cookie), Map.class);
        List<Map> items = (List<Map>) library.getBody().orElseThrow().get("items");
        assertEquals(1, items.size());
        assertEquals(Boolean.TRUE, items.get(0).get("favorite"));

        HttpResponse<Map> favorites = client.toBlocking().exchange(
                HttpRequest.GET("/api/library?favorites=true").header("Cookie", cookie), Map.class);
        List<Map> favoriteItems = (List<Map>) favorites.getBody().orElseThrow().get("items");
        assertEquals(1, favoriteItems.size());
        assertEquals(mediaId, ((Number) favoriteItems.get(0).get("id")).longValue());
    }

    @Test
    void removeFavorite() {
        String cookie = login();
        client.toBlocking().exchange(
                HttpRequest.PUT("/api/favorites/" + mediaId, "").header("Cookie", cookie));

        HttpResponse<?> delete = client.toBlocking().exchange(
                HttpRequest.DELETE("/api/favorites/" + mediaId).header("Cookie", cookie));
        assertEquals(HttpStatus.NO_CONTENT, delete.getStatus());

        HttpResponse<Map> favorites = client.toBlocking().exchange(
                HttpRequest.GET("/api/library?favorites=true").header("Cookie", cookie), Map.class);
        assertEquals(0L, ((Number) favorites.getBody().orElseThrow().get("total")).longValue());
    }

    @Test
    void favoriteUnknownItemReturnsNotFound() {
        String cookie = login();

        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(
                        HttpRequest.PUT("/api/favorites/999999", "").header("Cookie", cookie)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }

    @Test
    void favoritesRequireAuthentication() {
        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(HttpRequest.PUT("/api/favorites/" + mediaId, "")));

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
