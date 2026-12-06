package com.personal.stream.application.progress;

import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.WatchProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SaveProgressTest {

    private WatchProgressRepository repository;
    private SaveProgress saveProgress;

    @BeforeEach
    void setUp() {
        repository = mock(WatchProgressRepository.class);
        saveProgress = new SaveProgress(repository);
    }

    @Test
    void saveInsertsNewProgress() {
        when(repository.findByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4"))
                .thenReturn(Optional.empty());

        saveProgress.save(1L, 10L, "movie.mp4", 120, 600);

        ArgumentCaptor<WatchProgress> captor = ArgumentCaptor.forClass(WatchProgress.class);
        verify(repository).save(captor.capture());
        WatchProgress saved = captor.getValue();
        assertEquals(1L, saved.getUserId());
        assertEquals(10L, saved.getMediaItemId());
        assertEquals("movie.mp4", saved.getFileName());
        assertEquals(120, saved.getPositionSeconds());
        assertEquals(600, saved.getDurationSeconds());
        assertNotNull(saved.getUpdatedAt());
    }

    @Test
    void saveUpdatesExistingProgress() {
        WatchProgress existing = new WatchProgress(1L, 10L, "movie.mp4", 100, 600, Instant.now());
        when(repository.findByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4"))
                .thenReturn(Optional.of(existing));

        saveProgress.save(1L, 10L, "movie.mp4", 200, 600);

        verify(repository).save(existing);
        assertEquals(200, existing.getPositionSeconds());
    }

    @Test
    void saveClearsProgressWhenFinished() {
        saveProgress.save(1L, 10L, "movie.mp4", 595, 600);

        verify(repository).deleteByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4");
        verify(repository, never()).save(any());
    }

    @Test
    void saveClampsNegativePosition() {
        when(repository.findByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4"))
                .thenReturn(Optional.empty());

        saveProgress.save(1L, 10L, "movie.mp4", -5, 600);

        ArgumentCaptor<WatchProgress> captor = ArgumentCaptor.forClass(WatchProgress.class);
        verify(repository).save(captor.capture());
        assertEquals(0, captor.getValue().getPositionSeconds());
    }
}
