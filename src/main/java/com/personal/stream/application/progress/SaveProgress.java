package com.personal.stream.application.progress;

import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.WatchProgressRepository;
import jakarta.inject.Singleton;

import java.time.Instant;

/**
 * Upserts a user's playback position for a single file. A position within five
 * seconds of the end is treated as "finished" and clears the saved progress.
 */
@Singleton
public class SaveProgress {

    private static final double FINISH_THRESHOLD_SECONDS = 5;

    private final WatchProgressRepository watchProgressRepository;

    public SaveProgress(WatchProgressRepository watchProgressRepository) {
        this.watchProgressRepository = watchProgressRepository;
    }

    public void save(long userId, long mediaItemId, String fileName,
                     double positionSeconds, double durationSeconds) {
        double position = Math.max(0, positionSeconds);
        double duration = Math.max(0, durationSeconds);

        if (duration > 0 && position >= duration - FINISH_THRESHOLD_SECONDS) {
            watchProgressRepository.deleteByUserIdAndMediaItemIdAndFileName(userId, mediaItemId, fileName);
            return;
        }

        WatchProgress existing = watchProgressRepository
                .findByUserIdAndMediaItemIdAndFileName(userId, mediaItemId, fileName)
                .orElse(null);
        if (existing == null) {
            watchProgressRepository.save(new WatchProgress(
                    userId, mediaItemId, fileName, position, duration, Instant.now()));
        } else {
            existing.setPositionSeconds(position);
            existing.setDurationSeconds(duration);
            existing.setUpdatedAt(Instant.now());
            watchProgressRepository.save(existing);
        }
    }
}
