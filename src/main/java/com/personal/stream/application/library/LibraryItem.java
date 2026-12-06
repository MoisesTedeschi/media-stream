package com.personal.stream.application.library;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

/**
 * A media item as exposed by the library API, annotated with whether the
 * current user has it in their favorites.
 */
@Introspected
@Serdeable
public record LibraryItem(
        Long id,
        MediaType type,
        String title,
        Integer year,
        Integer durationSeconds,
        String resolution,
        String codec,
        boolean favorite
) {
    public static LibraryItem from(MediaItem item, boolean favorite) {
        return new LibraryItem(
                item.getId(),
                item.getType(),
                item.getTitle(),
                item.getYear(),
                item.getDurationSeconds(),
                item.getResolution(),
                item.getCodec(),
                favorite);
    }
}
