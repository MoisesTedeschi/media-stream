package com.personal.stream.web.http;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.MutableHttpResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityHeadersFilterTest {

    private final SecurityHeadersFilter filter = new SecurityHeadersFilter();

    @Test
    void addsHardeningHeaders() {
        MutableHttpResponse<?> response = HttpResponse.ok();

        filter.addHeaders(response);

        assertEquals("nosniff", response.getHeaders().get("X-Content-Type-Options"));
        assertEquals("DENY", response.getHeaders().get("X-Frame-Options"));
        assertEquals("no-referrer", response.getHeaders().get("Referrer-Policy"));
        assertEquals("camera=(), microphone=(), geolocation=()",
                response.getHeaders().get("Permissions-Policy"));
    }
}
