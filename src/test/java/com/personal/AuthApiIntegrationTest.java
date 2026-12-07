package com.personal;

import com.personal.stream.web.http.CorrelationIdFilter;
import io.micronaut.context.annotation.Property;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Boots the full application against a Testcontainers PostgreSQL and exercises
 * the session-auth flow end to end. Requires a running Docker daemon.
 */
@MicronautTest
@Tag("integration")
@Property(name = "admin.password", value = "admin-pass-123")
class AuthApiIntegrationTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void loginMeAndProfileFlow() {
        // 1. login as the bootstrap admin
        HttpResponse<?> login = client.toBlocking().exchange(
                HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "admin-pass-123"))
                        .contentType(MediaType.APPLICATION_JSON));
        assertEquals(HttpStatus.OK, login.getStatus());
        String cookie = sessionCookie(login);

        // 2. /me with the session cookie
        HttpResponse<Map> me = client.toBlocking().exchange(
                HttpRequest.GET("/api/auth/me").header("Cookie", cookie), Map.class);
        assertEquals(HttpStatus.OK, me.getStatus());
        Map body = me.getBody().orElseThrow();
        assertEquals("admin", body.get("username"));
        assertTrue(((List<?>) body.get("roles")).contains("ROLE_ADMIN"));
        assertTrue(body.containsKey("userId"));

        // 3. create a profile
        HttpResponse<Map> created = client.toBlocking().exchange(
                HttpRequest.POST("/api/profiles", Map.of("name", "Kids"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Cookie", cookie), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatus());
        assertEquals("Kids", created.getBody().orElseThrow().get("name"));

        // 4. list profiles
        HttpResponse<List<Map>> profiles = client.toBlocking().exchange(
                HttpRequest.GET("/api/profiles").header("Cookie", cookie), Argument.listOf(Map.class));
        assertEquals(HttpStatus.OK, profiles.getStatus());
        assertEquals(1, profiles.getBody().orElseThrow().size());
    }

    @Test
    void loginWithWrongPasswordReturns401() {
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "wrong"))
                                .contentType(MediaType.APPLICATION_JSON)));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void correlationIdIsEchoedWhenProvided() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "admin-pass-123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(CorrelationIdFilter.HEADER, "trace-abc-123"));
        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("trace-abc-123", response.getHeaders().get(CorrelationIdFilter.HEADER));
    }

    @Test
    void correlationIdIsGeneratedWhenAbsent() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/api/auth/login", Map.of("username", "admin", "password", "admin-pass-123"))
                        .contentType(MediaType.APPLICATION_JSON));
        assertEquals(HttpStatus.OK, response.getStatus());
        String id = response.getHeaders().get(CorrelationIdFilter.HEADER);
        assertNotNull(id);
        assertFalse(id.isBlank());
        assertDoesNotThrow(() -> UUID.fromString(id));
    }

    @Test
    void securedEndpointWithoutSessionReturns401() {
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(HttpRequest.GET("/api/auth/me")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    private String sessionCookie(HttpResponse<?> response) {
        return response.getHeaders().getAll("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSION="))
                .map(c -> c.split(";", 2)[0])
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No SESSION cookie in " + response.getHeaders().getAll("Set-Cookie")));
    }
}
