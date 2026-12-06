package com.personal.stream.application.library;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.port.LibraryScanner;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.Async;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Scans the library and upserts the discovered items by {@code path}.
 */
@Singleton
public class ScanLibrary {

    private final LibraryScanner libraryScanner;
    private final MediaRepository mediaRepository;

    public ScanLibrary(LibraryScanner libraryScanner, MediaRepository mediaRepository) {
        this.libraryScanner = libraryScanner;
        this.mediaRepository = mediaRepository;
    }

    /**
     * Synchronous scan: discovers items and persists them (insert or update by
     * {@code path}). Exposed directly so tests and other callers can run it
     * deterministically.
     */
    public int run() {
        List<MediaItem> items = libraryScanner.scan();
        int count = 0;
        for (MediaItem item : items) {
            mediaRepository.findByPath(item.getPath()).ifPresent(existing -> item.setId(existing.getId()));
            mediaRepository.save(item);
            count++;
        }
        return count;
    }

    /**
     * Asynchronous trigger used by the HTTP endpoint so a scan never blocks the
     * request thread.
     */
    @Async(TaskExecutors.IO)
    public CompletableFuture<Integer> scan() {
        return CompletableFuture.completedFuture(run());
    }
}
