package com.personal.stream.application.library;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

/**
 * Queries the library with optional type filtering and pagination.
 */
@Singleton
public class ListLibrary {

    private static final int MAX_PAGE_SIZE = 200;

    private final MediaRepository mediaRepository;

    public ListLibrary(MediaRepository mediaRepository) {
        this.mediaRepository = mediaRepository;
    }

    public LibraryPage list(MediaType type, String query, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        Pageable pageable = Pageable.from(Math.max(0, page), safeSize);
        String term = hasText(query) ? "%" + query.trim() + "%" : null;
        Page<MediaItem> result;
        if (term != null) {
            result = type == null
                    ? mediaRepository.searchByTitle(term, pageable)
                    : mediaRepository.searchByTitleAndType(type, term, pageable);
        } else {
            result = type == null
                    ? mediaRepository.findAll(pageable)
                    : mediaRepository.findByType(type, pageable);
        }
        return new LibraryPage(result.getContent(), result.getPageNumber(), result.getSize(), result.getTotalSize());
    }

    private boolean hasText(String query) {
        return query != null && !query.trim().isEmpty();
    }
}
