package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import jakarta.inject.Singleton;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Lists a user's favorites as a {@link LibraryPage}, ordered by title.
 */
@Singleton
public class ListFavorites {

    private final FavoriteRepository favoriteRepository;
    private final MediaRepository mediaRepository;

    public ListFavorites(FavoriteRepository favoriteRepository, MediaRepository mediaRepository) {
        this.favoriteRepository = favoriteRepository;
        this.mediaRepository = mediaRepository;
    }

    public LibraryPage list(long userId) {
        List<LibraryItem> items = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(Favorite::getMediaItemId)
                .map(mediaRepository::findById)
                .flatMap(Optional::stream)
                .map(item -> LibraryItem.from(item, true))
                .sorted(Comparator.comparing(LibraryItem::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new LibraryPage(items, 0, items.size(), items.size());
    }
}
