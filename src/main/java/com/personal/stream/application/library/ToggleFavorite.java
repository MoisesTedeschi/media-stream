package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.port.FavoriteRepository;
import jakarta.inject.Singleton;

import java.time.Instant;

/**
 * Adds or removes a media item from a user's favorites, idempotently.
 */
@Singleton
public class ToggleFavorite {

    private final FavoriteRepository favoriteRepository;

    public ToggleFavorite(FavoriteRepository favoriteRepository) {
        this.favoriteRepository = favoriteRepository;
    }

    public void add(long userId, long mediaItemId) {
        if (favoriteRepository.findByUserIdAndMediaItemId(userId, mediaItemId).isEmpty()) {
            favoriteRepository.save(new Favorite(userId, mediaItemId, Instant.now()));
        }
    }

    public void remove(long userId, long mediaItemId) {
        favoriteRepository.deleteByUserIdAndMediaItemId(userId, mediaItemId);
    }
}
