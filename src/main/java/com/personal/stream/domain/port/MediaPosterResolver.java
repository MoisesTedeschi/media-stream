package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.Poster;

import java.util.Optional;

/**
 * Resolves the poster image associated with a {@link MediaItem}, when the user
 * keeps one next to the media (a {@code poster.*}/{@code cover.*} file).
 */
public interface MediaPosterResolver {

    Optional<Poster> findPoster(MediaItem item);
}
