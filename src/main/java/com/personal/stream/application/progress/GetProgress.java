package com.personal.stream.application.progress;

import com.personal.stream.domain.port.WatchProgressRepository;
import jakarta.inject.Singleton;

import java.util.Optional;

/**
 * Reads the saved playback position for a single file, if any.
 */
@Singleton
public class GetProgress {

    private final WatchProgressRepository watchProgressRepository;

    public GetProgress(WatchProgressRepository watchProgressRepository) {
        this.watchProgressRepository = watchProgressRepository;
    }

    public Optional<ProgressPosition> get(long userId, long mediaItemId, String fileName) {
        return watchProgressRepository.findByUserIdAndMediaItemIdAndFileName(userId, mediaItemId, fileName)
                .map(p -> new ProgressPosition(p.getPositionSeconds(), p.getDurationSeconds()));
    }
}
