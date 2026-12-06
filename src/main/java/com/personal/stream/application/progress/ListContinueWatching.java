package com.personal.stream.application.progress;

import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.MediaRepository;
import com.personal.stream.domain.port.WatchProgressRepository;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the "continue watching" shelf for a user: the most recently watched
 * file of each media item, newest first, skipping entries that were barely
 * started.
 */
@Singleton
public class ListContinueWatching {

    private static final double MIN_POSITION_SECONDS = 5;

    private final WatchProgressRepository watchProgressRepository;
    private final MediaRepository mediaRepository;

    public ListContinueWatching(WatchProgressRepository watchProgressRepository,
                                MediaRepository mediaRepository) {
        this.watchProgressRepository = watchProgressRepository;
        this.mediaRepository = mediaRepository;
    }

    public List<ContinueWatchingItem> list(long userId) {
        Map<Long, WatchProgress> latestByItem = new LinkedHashMap<>();
        for (WatchProgress progress : watchProgressRepository.findByUserIdOrderByUpdatedAtDesc(userId)) {
            if (progress.getPositionSeconds() < MIN_POSITION_SECONDS) {
                continue;
            }
            latestByItem.putIfAbsent(progress.getMediaItemId(), progress);
        }

        List<ContinueWatchingItem> items = new ArrayList<>();
        for (WatchProgress progress : latestByItem.values()) {
            mediaRepository.findById(progress.getMediaItemId()).ifPresent(item ->
                    items.add(new ContinueWatchingItem(
                            item.getId(),
                            item.getType(),
                            item.getTitle(),
                            progress.getFileName(),
                            progress.getPositionSeconds(),
                            progress.getDurationSeconds())));
        }
        return items;
    }
}
