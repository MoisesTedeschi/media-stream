package com.personal.stream.web.auth;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;

/**
 * Credentials submitted to the login endpoint.
 */
@Introspected
@Serdeable
public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}
