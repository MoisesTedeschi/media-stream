package com.personal.stream.application.progress;

import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.WatchProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetProgressTest {

    private WatchProgressRepository repository;
    private GetProgress getProgress;

    @BeforeEach
    void setUp() {
        repository = mock(WatchProgressRepository.class);
        getProgress = new GetProgress(repository);
    }

    @Test
    void getReturnsSavedPosition() {
        when(repository.findByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4"))
                .thenReturn(Optional.of(new WatchProgress(1L, 10L, "movie.mp4", 120, 600, Instant.now())));

        Optional<ProgressPosition> position = getProgress.get(1L, 10L, "movie.mp4");

        assertTrue(position.isPresent());
        assertEquals(120, position.get().positionSeconds());
        assertEquals(600, position.get().durationSeconds());
    }

    @Test
    void getReturnsEmptyWhenMissing() {
        when(repository.findByUserIdAndMediaItemIdAndFileName(1L, 10L, "movie.mp4"))
                .thenReturn(Optional.empty());

        assertTrue(getProgress.get(1L, 10L, "movie.mp4").isEmpty());
    }
}
