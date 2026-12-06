package com.personal.stream.application.library;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * A page of {@link LibraryItem library items} plus pagination metadata.
 */
@Introspected
@Serdeable
public record LibraryPage(List<LibraryItem> items, int page, int size, long total) {
}
