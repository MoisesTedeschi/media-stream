package com.personal.stream.domain.model;

/**
 * Technical metadata extracted from a media file by a probe (e.g. ffprobe).
 * Every field is optional: a probe may fail to determine any of them without
 * that being an error.
 */
public record MediaMetadata(Integer durationSeconds, String resolution, String codec) {
}
