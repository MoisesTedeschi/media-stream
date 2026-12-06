package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Queries the library with optional type filtering and pagination, marking each
 * returned item with whether the requesting user has favorited it.
 */
@Singleton
public class ListLibrary {

    private static final int MAX_PAGE_SIZE = 200;

    private final MediaRepository mediaRepository;
    private final FavoriteRepository favoriteRepository;

    public ListLibrary(MediaRepository mediaRepository, FavoriteRepository favoriteRepository) {
        this.mediaRepository = mediaRepository;
        this.favoriteRepository = favoriteRepository;
    }

    public LibraryPage list(MediaType type, String query, int page, int size, long userId) {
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
        Set<Long> favoriteIds = favoriteRepository.findByUserId(userId).stream()
                .map(Favorite::getMediaItemId)
                .collect(Collectors.toSet());
        List<LibraryItem> items = result.getContent().stream()
                .map(item -> LibraryItem.from(item, favoriteIds.contains(item.getId())))
                .toList();
        return new LibraryPage(items, result.getPageNumber(), result.getSize(), result.getTotalSize());
    }

    private boolean hasText(String query) {
        return query != null && !query.trim().isEmpty();
    }
}
