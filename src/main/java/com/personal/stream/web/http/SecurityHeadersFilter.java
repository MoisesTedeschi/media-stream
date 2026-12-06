package com.personal.stream.web.http;

import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.ResponseFilter;
import io.micronaut.http.annotation.ServerFilter;

/**
 * Adds baseline hardening headers to every response. A full Content-Security-Policy
 * is deferred to the frontend phase, where the exact asset strategy is known.
 */
@ServerFilter("/**")
public class SecurityHeadersFilter {

    @ResponseFilter
    public void addHeaders(MutableHttpResponse<?> response) {
        response.getHeaders()
                .add("X-Content-Type-Options", "nosniff")
                .add("X-Frame-Options", "DENY")
                .add("Referrer-Policy", "no-referrer")
                .add("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
    }
}
