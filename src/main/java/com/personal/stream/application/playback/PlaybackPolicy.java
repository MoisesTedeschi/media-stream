package com.personal.stream.application.playback;

import com.personal.stream.domain.model.MediaExtensions;
import io.micronaut.http.MediaType;
import jakarta.inject.Singleton;

import java.util.Set;

/**
 * Decides how a file is played: directly (browser-native formats and all
 * audio) or via on-the-fly HLS transcoding (non-native video).
 */
@Singleton
public class PlaybackPolicy {

    private static final Set<String> DIRECT_VIDEO = Set.of("mp4", "m4v", "webm");

    /**
     * Audio is always served directly; video is direct only for browser-native
     * containers (mp4/m4v/webm). Everything else is HLS-transcoded.
     */
    public boolean isDirectPlayable(String fileName) {
        String extension = MediaExtensions.extensionOf(fileName);
        if (extension == null) {
            return false;
        }
        return MediaExtensions.AUDIO.contains(extension) || DIRECT_VIDEO.contains(extension);
    }

    public MediaType mediaTypeOf(String fileName) {
        String extension = MediaExtensions.extensionOf(fileName);
        if (extension == null) {
            return MediaType.of("application/octet-stream");
        }
        return switch (extension) {
            case "mp4", "m4v" -> MediaType.of("video/mp4");
            case "webm" -> MediaType.of("video/webm");
            case "mp3" -> MediaType.of("audio/mpeg");
            case "m4a", "aac" -> MediaType.of("audio/mp4");
            case "ogg", "opus" -> MediaType.of("audio/ogg");
            case "wav" -> MediaType.of("audio/wav");
            case "flac" -> MediaType.of("audio/flac");
            default -> MediaType.of("application/octet-stream");
        };
    }
}
