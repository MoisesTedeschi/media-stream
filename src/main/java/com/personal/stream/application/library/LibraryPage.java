package com.personal.stream.application.library;

import com.personal.stream.domain.model.MediaItem;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * A page of {@link MediaItem media items} plus pagination metadata.
 */
@Introspected
@Serdeable
public record LibraryPage(List<MediaItem> items, int page, int size, long total) {
}
