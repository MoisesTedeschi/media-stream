package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListFavoritesTest {

    private FavoriteRepository favoriteRepository;
    private MediaRepository mediaRepository;
    private ListFavorites listFavorites;

    @BeforeEach
    void setUp() {
        favoriteRepository = mock(FavoriteRepository.class);
        mediaRepository = mock(MediaRepository.class);
        listFavorites = new ListFavorites(favoriteRepository, mediaRepository);
    }

    @Test
    void listReturnsFavoritedItemsSortedByTitle() {
        MediaItem bravo = item(2L, "Bravo");
        MediaItem alpha = item(1L, "Alpha");
        when(favoriteRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(
                        new Favorite(1L, 2L, Instant.now()),
                        new Favorite(1L, 1L, Instant.now())));
        when(mediaRepository.findById(2L)).thenReturn(Optional.of(bravo));
        when(mediaRepository.findById(1L)).thenReturn(Optional.of(alpha));

        LibraryPage page = listFavorites.list(1L);

        assertEquals(2, page.items().size());
        assertEquals(2L, page.total());
        assertEquals("Alpha", page.items().get(0).title());
        assertEquals("Bravo", page.items().get(1).title());
        assertTrue(page.items().get(0).favorite());
    }

    @Test
    void listSkipsMissingMediaItems() {
        when(favoriteRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(new Favorite(1L, 99L, Instant.now())));
        when(mediaRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(listFavorites.list(1L).items().isEmpty());
    }

    private MediaItem item(long id, String title) {
        MediaItem item = new MediaItem(MediaType.FILM, title, "/p/" + id);
        item.setId(id);
        return item;
    }
}
