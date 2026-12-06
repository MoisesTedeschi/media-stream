package com.personal.stream.domain.model;

/**
 * A local poster image for a {@link MediaItem}, resolved from a
 * {@code poster.*}/{@code cover.*} file beside the item's own media.
 *
 * @param path        absolute path on the host filesystem
 * @param contentType MIME type of the image (e.g. {@code image/jpeg})
 */
public record Poster(String path, String contentType) {
}
