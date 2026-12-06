package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaMetadata;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Extracts technical metadata from a media file. Kept behind an interface so
 * scans can be tested without invoking a real external tool. Implementations
 * must be tolerant: a file that cannot be probed yields an empty result.
 */
public interface MediaProbe {

    Optional<MediaMetadata> probe(Path file);
}
