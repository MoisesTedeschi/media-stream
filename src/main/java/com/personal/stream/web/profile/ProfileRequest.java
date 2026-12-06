package com.personal.stream.web.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating a viewing profile.
 */
public record ProfileRequest(
        @NotBlank @Size(max = 100) String name
) {
}
