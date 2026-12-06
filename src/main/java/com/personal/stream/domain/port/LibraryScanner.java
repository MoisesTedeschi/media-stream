package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaItem;

import java.util.List;

/**
 * Discovers {@link MediaItem media items} on disk. Implementations walk one or
 * more configured roots; the discovery strategy is an infrastructure detail.
 */
public interface LibraryScanner {

    List<MediaItem> scan();
}
