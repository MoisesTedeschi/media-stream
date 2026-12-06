package com.personal.stream.application.playback;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

/**
 * A playable file of a media item, with the resolved playback URL and whether
 * it can be streamed directly or must be transcoded to HLS.
 */
@Introspected
@Serdeable
public record PlayableFile(String name, long sizeBytes, boolean directPlayable, String playUrl) {
}
