package com.personal.stream.application.library;

import com.personal.stream.domain.model.Favorite;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListLibraryTest {

    private MediaRepository mediaRepository;
    private FavoriteRepository favoriteRepository;
    private ListLibrary listLibrary;

    @BeforeEach
    void setUp() {
        mediaRepository = mock(MediaRepository.class);
        favoriteRepository = mock(FavoriteRepository.class);
        when(favoriteRepository.findByUserId(anyLong())).thenReturn(List.of());
        listLibrary = new ListLibrary(mediaRepository, favoriteRepository);
    }

    @Test
    void listWithoutTypeUsesFindAll() {
        MediaItem item = new MediaItem(MediaType.FILM, "Film", "/f");
        Page<MediaItem> page = pageWith(List.of(item), 1);
        when(mediaRepository.findAll(any(Pageable.class))).thenReturn(page);

        LibraryPage result = listLibrary.list(null, null, 0, 10, 1L);

        assertEquals(1, result.items().size());
        assertEquals(1L, result.total());
        verify(mediaRepository).findAll(any(Pageable.class));
    }

    @Test
    void listWithTypeUsesFindByType() {
        Page<MediaItem> page = pageWith(List.of(), 0);
        when(mediaRepository.findByType(eq(MediaType.SERIES), any(Pageable.class))).thenReturn(page);

        LibraryPage result = listLibrary.list(MediaType.SERIES, null, 0, 10, 1L);

        assertEquals(0, result.items().size());
        verify(mediaRepository).findByType(eq(MediaType.SERIES), any(Pageable.class));
    }

    @Test
    void listWithQueryUsesSearchByTitle() {
        Page<MediaItem> page = pageWith(List.of(), 0);
        when(mediaRepository.searchByTitle(eq("%matrix%"), any(Pageable.class))).thenReturn(page);

        LibraryPage result = listLibrary.list(null, "matrix", 0, 10, 1L);

        assertEquals(0, result.items().size());
        verify(mediaRepository).searchByTitle(eq("%matrix%"), any(Pageable.class));
    }

    @Test
    void listWithQueryAndTypeUsesSearchByTitleAndType() {
        Page<MediaItem> page = pageWith(List.of(), 0);
        when(mediaRepository.searchByTitleAndType(eq(MediaType.SERIES), eq("%break%"), any(Pageable.class)))
                .thenReturn(page);

        listLibrary.list(MediaType.SERIES, "break", 0, 10, 1L);

        verify(mediaRepository).searchByTitleAndType(eq(MediaType.SERIES), eq("%break%"), any(Pageable.class));
    }

    @Test
    void blankQueryFallsBackToFindAll() {
        Page<MediaItem> page = pageWith(List.of(), 0);
        when(mediaRepository.findAll(any(Pageable.class))).thenReturn(page);

        listLibrary.list(null, "   ", 0, 10, 1L);

        verify(mediaRepository).findAll(any(Pageable.class));
    }

    @Test
    void listClampsPageSize() {
        Page<MediaItem> page = pageWith(List.of(), 0);
        when(mediaRepository.findAll(any(Pageable.class))).thenReturn(page);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        listLibrary.list(null, null, 0, 500, 1L);

        verify(mediaRepository).findAll(captor.capture());
        assertEquals(200, captor.getValue().getSize());
    }

    @Test
    void listMarksFavoriteItems() {
        MediaItem favorited = new MediaItem(MediaType.FILM, "Fav", "/fav");
        favorited.setId(7L);
        MediaItem plain = new MediaItem(MediaType.FILM, "Plain", "/plain");
        plain.setId(8L);
        Page<MediaItem> page = pageWith(List.of(favorited, plain), 2);
        when(mediaRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(favoriteRepository.findByUserId(1L)).thenReturn(List.of(new Favorite(1L, 7L, Instant.now())));

        LibraryPage result = listLibrary.list(null, null, 0, 10, 1L);

        assertEquals(2, result.items().size());
        assertTrue(result.items().get(0).favorite());
        assertFalse(result.items().get(1).favorite());
    }

    @SuppressWarnings("unchecked")
    private Page<MediaItem> pageWith(List<MediaItem> content, long total) {
        Page<MediaItem> page = mock(Page.class);
        when(page.getContent()).thenReturn(content);
        when(page.getPageNumber()).thenReturn(0);
        when(page.getSize()).thenReturn(10);
        when(page.getTotalSize()).thenReturn(total);
        return page;
    }
}
