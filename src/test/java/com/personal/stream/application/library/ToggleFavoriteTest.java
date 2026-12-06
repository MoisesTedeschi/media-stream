package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.port.FavoriteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ToggleFavoriteTest {

    private FavoriteRepository favoriteRepository;
    private ToggleFavorite toggleFavorite;

    @BeforeEach
    void setUp() {
        favoriteRepository = mock(FavoriteRepository.class);
        toggleFavorite = new ToggleFavorite(favoriteRepository);
    }

    @Test
    void addInsertsWhenAbsent() {
        when(favoriteRepository.findByUserIdAndMediaItemId(1L, 10L)).thenReturn(Optional.empty());

        toggleFavorite.add(1L, 10L);

        verify(favoriteRepository).save(any(Favorite.class));
    }

    @Test
    void addIsIdempotentWhenPresent() {
        when(favoriteRepository.findByUserIdAndMediaItemId(1L, 10L))
                .thenReturn(Optional.of(new Favorite(1L, 10L, Instant.now())));

        toggleFavorite.add(1L, 10L);

        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void removeDeletes() {
        toggleFavorite.remove(1L, 10L);

        verify(favoriteRepository).deleteByUserIdAndMediaItemId(1L, 10L);
    }
}
