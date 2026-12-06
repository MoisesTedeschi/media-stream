package com.personal.stream.domain.model;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Shared classification of media file extensions. Used by the library scanner,
 * the file resolver and the playback policy so that what the scanner catalogues
 * is exactly what playback can resolve.
 */
public final class MediaExtensions {

    public static final Set<String> VIDEO = Set.of(
            "mp4", "mkv", "avi", "mov", "m4v", "webm", "ts", "mpg", "mpeg", "wmv", "flv", "m2ts");
    public static final Set<String> AUDIO = Set.of(
            "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav", "wma", "alac", "aiff");

    private MediaExtensions() {
    }

    public static String extensionOf(String name) {
        if (name == null) {
            return null;
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? null : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean hasExtension(Path path, Set<String> extensions) {
        String extension = extensionOf(path.getFileName().toString());
        return extension != null && extensions.contains(extension);
    }

    public static boolean isVideoFile(Path path) {
        return hasExtension(path, VIDEO);
    }

    public static boolean isAudioFile(Path path) {
        return hasExtension(path, AUDIO);
    }

    public static boolean isVideo(String name) {
        String extension = extensionOf(name);
        return extension != null && VIDEO.contains(extension);
    }

    public static boolean isAudio(String name) {
        String extension = extensionOf(name);
        return extension != null && AUDIO.contains(extension);
    }

    public static Set<String> forType(MediaType type) {
        return type == MediaType.MUSIC ? AUDIO : VIDEO;
    }
}
