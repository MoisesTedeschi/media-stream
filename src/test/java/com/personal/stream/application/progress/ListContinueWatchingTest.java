package com.personal.stream.application.progress;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.MediaRepository;
import com.personal.stream.domain.port.WatchProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListContinueWatchingTest {

    private WatchProgressRepository watchProgressRepository;
    private MediaRepository mediaRepository;
    private ListContinueWatching listContinueWatching;

    @BeforeEach
    void setUp() {
        watchProgressRepository = mock(WatchProgressRepository.class);
        mediaRepository = mock(MediaRepository.class);
        listContinueWatching = new ListContinueWatching(watchProgressRepository, mediaRepository);
    }

    @Test
    void listReturnsLatestFilePerItemOrderedNewestFirst() {
        WatchProgress olderEpisode = progress(10L, "S01E01.mkv", 100);
        WatchProgress latestEpisode = progress(10L, "S01E02.mkv", 200);
        WatchProgress otherItem = progress(20L, "movie.mp4", 300);
        when(watchProgressRepository.findByUserIdOrderByUpdatedAtDesc(1L))
                .thenReturn(List.of(otherItem, latestEpisode, olderEpisode));
        MediaItem series = item(10L, MediaType.SERIES, "Show");
        MediaItem film = item(20L, MediaType.FILM, "Movie");
        when(mediaRepository.findById(10L)).thenReturn(Optional.of(series));
        when(mediaRepository.findById(20L)).thenReturn(Optional.of(film));

        List<ContinueWatchingItem> items = listContinueWatching.list(1L);

        assertEquals(2, items.size());
        assertEquals(20L, items.get(0).mediaItemId());
        assertEquals("movie.mp4", items.get(0).fileName());
        assertEquals(10L, items.get(1).mediaItemId());
        assertEquals("S01E02.mkv", items.get(1).fileName());
    }

    @Test
    void listSkipsBarelyStartedEntries() {
        WatchProgress started = progress(10L, "movie.mp4", 2);
        when(watchProgressRepository.findByUserIdOrderByUpdatedAtDesc(1L)).thenReturn(List.of(started));

        assertTrue(listContinueWatching.list(1L).isEmpty());
    }

    @Test
    void listSkipsMissingMediaItems() {
        WatchProgress orphan = progress(99L, "movie.mp4", 120);
        when(watchProgressRepository.findByUserIdOrderByUpdatedAtDesc(1L)).thenReturn(List.of(orphan));
        when(mediaRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(listContinueWatching.list(1L).isEmpty());
    }

    private WatchProgress progress(long mediaItemId, String fileName, double position) {
        return new WatchProgress(1L, mediaItemId, fileName, position, 600, Instant.now());
    }

    private MediaItem item(long id, MediaType type, String title) {
        MediaItem item = new MediaItem(type, title, "/path/" + id);
        item.setId(id);
        return item;
    }
}
