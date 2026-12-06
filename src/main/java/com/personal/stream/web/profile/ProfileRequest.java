package com.personal.stream.web.profile;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating a viewing profile.
 */
@Introspected
@Serdeable
public record ProfileRequest(
        @NotBlank @Size(max = 100) String name
) {
}
