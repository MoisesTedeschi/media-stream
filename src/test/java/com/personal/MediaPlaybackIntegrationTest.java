package com.personal;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.MediaRepository;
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
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the playback endpoints end to end: file listing and direct HTTP
 * Range streaming (200 full + 206 partial). Requires a running Docker daemon.
 */
@MicronautTest(transactional = false)
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
class MediaPlaybackIntegrationTest {

    private static final byte[] CONTENT = "0123456789".repeat(200).getBytes(StandardCharsets.UTF_8);

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    MediaRepository mediaRepository;

    @TempDir
    Path temp;

    private long mediaId;

    @BeforeEach
    void seedItem() throws IOException {
        Path file = temp.resolve("movie.mp4");
        Files.write(file, CONTENT);
        MediaItem item = mediaRepository.save(new MediaItem(MediaType.FILM, "Test Movie", file.toString()));
        mediaId = item.getId();
    }

    @Test
    void listsFilesWithPlaybackUrls() {
        String cookie = login();

        HttpResponse<List<Map>> response = client.toBlocking().exchange(
                HttpRequest.GET("/api/media/" + mediaId + "/files").header("Cookie", cookie),
                Argument.listOf(Map.class));

        assertEquals(HttpStatus.OK, response.getStatus());
        List<Map> files = response.getBody().orElseThrow();
        assertEquals(1, files.size());
        Map<?, ?> file = files.get(0);
        assertEquals("movie.mp4", file.get("name"));
        assertEquals(Boolean.TRUE, file.get("directPlayable"));
        assertEquals("video", file.get("kind"));
        assertEquals("/api/play/" + mediaId + "/movie.mp4", file.get("playUrl"));
    }

    @Test
    void streamsFullFile() {
        String cookie = login();

        HttpResponse<byte[]> response = client.toBlocking().exchange(
                HttpRequest.GET("/api/play/" + mediaId + "/movie.mp4").header("Cookie", cookie),
                byte[].class);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertArrayEquals(CONTENT, response.getBody().orElseThrow());
    }

    @Test
    void streamsByteRange() {
        String cookie = login();

        HttpResponse<byte[]> response = client.toBlocking().exchange(
                HttpRequest.GET("/api/play/" + mediaId + "/movie.mp4")
                        .header("Cookie", cookie)
                        .header("Range", "bytes=100-199"),
                byte[].class);

        assertEquals(HttpStatus.PARTIAL_CONTENT, response.getStatus());
        assertArrayEquals(Arrays.copyOfRange(CONTENT, 100, 200), response.getBody().orElseThrow());
        String contentRange = response.getHeaders().get("Content-Range");
        assertTrue(contentRange != null && contentRange.contains("100-199"), "unexpected Content-Range: " + contentRange);
    }

    @Test
    void posterReturnsImageBytes() throws IOException {
        Path folder = temp.resolve("with-poster");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("movie.mkv"), "x");
        byte[] posterBytes = "poster-image".getBytes(StandardCharsets.UTF_8);
        Files.write(folder.resolve("poster.jpg"), posterBytes);
        MediaItem item = mediaRepository.save(new MediaItem(MediaType.FILM, "Poster Movie", folder.toString()));
        String cookie = login();

        HttpResponse<byte[]> response = client.toBlocking().exchange(
                HttpRequest.GET("/api/media/" + item.getId() + "/poster").header("Cookie", cookie),
                byte[].class);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertArrayEquals(posterBytes, response.getBody().orElseThrow());
        String contentType = response.getHeaders().get("Content-Type");
        assertTrue(contentType != null && contentType.startsWith("image/"),
                "unexpected Content-Type: " + contentType);
    }

    @Test
    void posterMissingReturnsNotFound() {
        String cookie = login();

        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(
                        HttpRequest.GET("/api/media/" + mediaId + "/poster").header("Cookie", cookie)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }

    @Test
    void posterUnknownItemReturnsNotFound() {
        String cookie = login();

        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(
                        HttpRequest.GET("/api/media/999999/poster").header("Cookie", cookie)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }

    @Test
    void playbackRequiresAuthentication() {
        HttpClientResponseException error = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(HttpRequest.GET("/api/media/" + mediaId + "/files")));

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
