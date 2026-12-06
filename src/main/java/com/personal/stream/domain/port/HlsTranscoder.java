package com.personal.stream.domain.port;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Transcodes a single media file into an on-the-fly HLS rendition written to
 * {@code outputDir}. Returns the playlist path on success, empty on failure.
 */
public interface HlsTranscoder {

    Optional<Path> transcode(Path file, Path outputDir);
}
