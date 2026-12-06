package com.personal.stream.application.progress;

import com.personal.stream.domain.model.MediaType;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

/**
 * One row of the "continue watching" shelf: the most recently watched file of a
 * media item, with its saved position.
 */
@Introspected
@Serdeable
public record ContinueWatchingItem(
        long mediaItemId,
        MediaType type,
        String title,
        String fileName,
        double positionSeconds,
        double durationSeconds
) {
}
