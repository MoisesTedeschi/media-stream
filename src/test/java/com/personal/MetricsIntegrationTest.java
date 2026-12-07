package com.personal;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the Micrometer/Prometheus management endpoints: they are gated
 * behind a session and expose the business metrics after a play request.
 * Requires a running Docker daemon.
 */
@MicronautTest(transactional = false)
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
class MetricsIntegrationTest {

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
        Files.write(file, "0123456789".repeat(200).getBytes(StandardCharsets.UTF_8));
        MediaItem item = mediaRepository.save(new MediaItem(MediaType.FILM, "Metrics Movie", file.toString()));
        mediaId = item.getId();
    }

    @Test
    void metricsEndpointsRequireAuthentication() {
        HttpClientResponseException prometheus = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(HttpRequest.GET("/prometheus")));
        assertEquals(HttpStatus.UNAUTHORIZED, prometheus.getStatus());

        HttpClientResponseException metrics = assertThrows(
                HttpClientResponseException.class,
                () -> client.toBlocking().exchange(HttpRequest.GET("/metrics")));
        assertEquals(HttpStatus.UNAUTHORIZED, metrics.getStatus());
    }

    @Test
    void prometheusExposesBusinessMetricsAfterPlay() {
        String cookie = login();
        HttpResponse<byte[]> play = client.toBlocking().exchange(
                HttpRequest.GET("/api/play/" + mediaId + "/movie.mp4").header("Cookie", cookie),
                byte[].class);
        assertEquals(HttpStatus.OK, play.getStatus());

        HttpResponse<String> metrics = client.toBlocking().exchange(
                HttpRequest.GET("/prometheus").header("Cookie", cookie), String.class);
        assertEquals(HttpStatus.OK, metrics.getStatus());
        String body = metrics.getBody().orElseThrow();
        assertTrue(body.contains("media_stream_play_requests_total"),
                "prometheus output should expose the play counter");
        assertTrue(body.contains("jvm_memory_used_bytes"),
                "prometheus output should expose built-in JVM metrics");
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
