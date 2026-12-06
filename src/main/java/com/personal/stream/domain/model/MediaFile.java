package com.personal.stream.domain.model;

/**
 * A single playable file within a {@link MediaItem} (a loose file, a film file
 * or one episode/track of a series/album).
 *
 * @param name     file name, unique within the item and used in playback URLs
 * @param path     absolute path on the host filesystem
 * @param sizeBytes size in bytes
 */
public record MediaFile(String name, String path, long sizeBytes) {
}
