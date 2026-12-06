package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;

import java.util.List;
import java.util.Optional;

/**
 * Resolves the playable files behind a {@link MediaItem}: a single loose file
 * for a film, or every episode/track for a series or album.
 */
public interface MediaFileResolver {

    List<MediaFile> listFiles(MediaItem item);

    Optional<MediaFile> find(MediaItem item, String fileName);
}
