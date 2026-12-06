package com.personal.stream.web.progress;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Playback position submitted by the client for a single file.
 */
@Introspected
@Serdeable
public record ProgressRequest(double positionSeconds, double durationSeconds) {
}
