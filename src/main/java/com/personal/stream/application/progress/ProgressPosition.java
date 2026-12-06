package com.personal.stream.application.progress;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Saved playback position for a single file.
 */
@Introspected
@Serdeable
public record ProgressPosition(double positionSeconds, double durationSeconds) {
}
